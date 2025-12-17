package transaction;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.RMISecurityManager;
import java.rmi.registry.LocateRegistry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import lockmgr.DeadlockException;
import lockmgr.LockManager;

/**
 * ResourceManagerImpl - 资源管理器实现
 * 
 * 功能说明：
 * - 管理特定类型的资源（航班/酒店/租车/客户/预订）
 * - 实现 Shadow Paging 保证原子性
 * - 实现严格两阶段锁保证隔离性
 * - 使用 Java 序列化实现持久化
 * - 支持故障注入用于测试系统健壮性
 * - 实现 2PC 协议的参与者角色
 * 
 * 持久化机制：
 * - 主表：data/<tablename>
 * - 事务表：data/<xid>/<tablename>（Shadow Page）
 * - 事务日志：data/transactions.log
 * 
 * Shadow Paging 原理：
 * - 主表存储已提交的数据
 * - 每个事务有独立的事务表（增量）
 * - 事务表继承主表（读主表，写事务表）
 * - commit：将事务表合并到主表
 * - abort：直接删除事务表
 * 
 * 故障恢复：
 * - 启动时加载 transactions.log 获取未完成的事务
 * - 加载事务表并重新加锁（relockAll）
 * - 重新向 TM 注册（enlist）
 * 
 * @author DDB Project Team
 */
public class ResourceManagerImpl extends java.rmi.server.UnicastRemoteObject implements ResourceManager
{
    /** 事务日志文件名 */
    protected final static String TRANSACTION_LOG_FILENAME = "transactions.log";

    /** RM 标识符 */
    protected String myRMIName = null;

    /** 故障注入时机 */
    protected String dieTime = "NoDie";

    /** 活跃事务集合 */
    protected HashSet<Integer> xids = new HashSet<Integer>();

    /** TM 引用 */
    protected TransactionManager tm = null;

    /** 锁管理器 */
    protected LockManager lm = new LockManager();

    /** 表缓存：(xid -> (tablename -> RMTable)) */
    protected Hashtable tables = new Hashtable();

    /**
     * 主函数：启动 RM 服务
     * 
     * @param args 命令行参数
     */
    public static void main(String args[])
    {
        System.setSecurityManager(new RMISecurityManager());

        String rmiName = System.getProperty("rmiName");
        if (rmiName == null || rmiName.equals(""))
        {
            System.err.println("[RM] No RMI name given");
            System.exit(1);
        }

        String rmiPort = System.getProperty("rmiPort");
        int port = 1099; // 默认 RMI Registry 端口
        
        if (rmiPort == null)
        {
            rmiPort = "";
        }
        else if (!rmiPort.equals(""))
        {
            try
            {
                port = Integer.parseInt(rmiPort);
            }
            catch (NumberFormatException e)
            {
                System.err.println("[RM] Invalid port number: " + rmiPort);
                System.exit(1);
            }
            rmiPort = "//:" + rmiPort + "/";
        }

        try
        {
            // 创建 RMI Registry
            try
            {
                LocateRegistry.createRegistry(port);
                System.out.println("[RM] RMI Registry created on port " + port);
            }
            catch (RemoteException e)
            {
                // Registry 可能已经存在，尝试使用现有的
                System.out.println("[RM] Using existing RMI Registry on port " + port);
            }
            
            ResourceManagerImpl obj = new ResourceManagerImpl(rmiName);
            Naming.rebind(rmiPort + rmiName, obj);
            System.out.println("[RM] " + rmiName + " bound and ready");
        }
        catch (Exception e)
        {
            System.err.println("[RM] " + rmiName + " not bound: " + e);
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * 构造函数
     * 
     * @param rmiName RM 名称
     * @throws RemoteException RMI 异常
     */
    public ResourceManagerImpl(String rmiName) throws RemoteException
    {
        myRMIName = rmiName;
        dieTime = "NoDie";

        // 故障恢复
        recover();

        // 连接到 TM
        while (!reconnect())
        {
            try
            {
                Thread.sleep(500);
            }
            catch (InterruptedException e)
            {
            }
        }

        // 启动心跳线程
        new Thread()
        {
            public void run()
            {
                while (true)
                {
                    try
                    {
                        if (tm != null)
                            tm.ping();
                    }
                    catch (Exception e)
                    {
                        tm = null;
                    }

                    if (tm == null)
                    {
                        reconnect();
                    }
                    
                    try
                    {
                        Thread.sleep(500);
                    }
                    catch (InterruptedException e)
                    {
                    }
                }
            }
        }.start();
    }

    /**
     * 故障恢复
     * 
     * 功能说明：
     * - 从磁盘加载事务日志
     * - 加载主表
     * - 加载事务表并重新加锁
     */
    public void recover()
    {
        System.out.println("[RM] Starting recovery...");
        
        // 加载事务日志
        HashSet<Integer> t_xids = loadTransactionLogs();
        if (t_xids != null)
            xids = t_xids;

        System.out.println("[RM] Found " + xids.size() + " active transactions");

        // 创建 data 目录
        File dataDir = new File("data");
        if (!dataDir.exists())
        {
            dataDir.mkdirs();
        }
        
        File[] datas = dataDir.listFiles();
        if (datas == null)
        {
            System.out.println("[RM] No data files found");
            return;
        }

        // 加载主表
        for (int i = 0; i < datas.length; i++)
        {
            if (datas[i].isDirectory() || datas[i].getName().equals(TRANSACTION_LOG_FILENAME))
            {
                continue;
            }
            getTable(datas[i].getName());
            System.out.println("[RM] Loaded main table: " + datas[i].getName());
        }

        // 加载事务表
        for (int i = 0; i < datas.length; i++)
        {
            if (!datas[i].isDirectory())
                continue;
                
            File[] xdatas = datas[i].listFiles();
            if (xdatas == null)
                continue;
                
            int xid = Integer.parseInt(datas[i].getName());
            if (!xids.contains(new Integer(xid)))
            {
                System.err.println("[RM] WARNING: Orphan transaction directory: " + xid);
                continue;
            }
            
            System.out.println("[RM] Recovering transaction " + xid);
            for (int j = 0; j < xdatas.length; j++)
            {
                RMTable xtable = getTable(xid, xdatas[j].getName());
                try
                {
                    xtable.relockAll();
                    System.out.println("[RM] Relocked table: " + xdatas[j].getName() + " for xid " + xid);
                }
                catch (DeadlockException e)
                {
                    throw new RuntimeException("Deadlock during recovery", e);
                }
            }
        }
        
        System.out.println("[RM] Recovery completed");
    }

    /**
     * 重新连接到 TM
     * 
     * @return 如果成功返回 true
     */
    public boolean reconnect()
    {
        Properties prop = new Properties();
        try
        {
            prop.load(new FileInputStream("conf/ddb.conf"));
        }
        catch (Exception e1)
        {
            System.err.println("[RM] Failed to load config: " + e1);
            return false;
        }
        
        String rmiPort = prop.getProperty("tm.port");
        if (rmiPort == null)
        {
            rmiPort = "";
        }
        else if (!rmiPort.equals(""))
        {
            rmiPort = "//:" + rmiPort + "/";
        }

        try
        {
            tm = (TransactionManager) Naming.lookup(rmiPort + TransactionManager.RMIName);
            System.out.println("[RM] " + myRMIName + " connected to TM");
            
            // 重新注册所有活跃事务
            for (Integer xid : xids)
            {
                System.out.println("[RM] Re-enlisting transaction " + xid);
                tm.enlist(xid.intValue(), this);
                
                // 故障注入：AfterEnlist
                if (dieTime.equals("AfterEnlist"))
                    dieNow();
            }
        }
        catch (Exception e)
        {
            System.err.println("[RM] Failed to connect to TM: " + e);
            return false;
        }

        return true;
    }

    /**
     * 获取 TM 引用（自动重连）
     * 
     * @return TM 引用
     * @throws TransactionManagerUnaccessibleException 如果 TM 不可达
     */
    public TransactionManager getTransactionManager() throws TransactionManagerUnaccessibleException
    {
        if (tm != null)
        {
            try
            {
                tm.ping();
            }
            catch (RemoteException e)
            {
                tm = null;
            }
        }
        
        if (tm == null)
        {
            if (!reconnect())
                tm = null;
        }
        
        if (tm == null)
            throw new TransactionManagerUnaccessibleException();
        else
            return tm;
    }

    // ========== 持久化方法 ==========

    /**
     * 加载表
     * 
     * @param file 表文件
     * @return RMTable 对象，如果失败返回 null
     */
    protected RMTable loadTable(File file)
    {
        ObjectInputStream oin = null;
        try
        {
            oin = new ObjectInputStream(new FileInputStream(file));
            return (RMTable) oin.readObject();
        }
        catch (Exception e)
        {
            return null;
        }
        finally
        {
            try
            {
                if (oin != null)
                    oin.close();
            }
            catch (IOException e1)
            {
            }
        }
    }

    /**
     * 存储表
     * 
     * @param table RMTable 对象
     * @param file 表文件
     * @return 如果成功返回 true
     */
    protected boolean storeTable(RMTable table, File file)
    {
        file.getParentFile().mkdirs();
        ObjectOutputStream oout = null;
        try
        {
            oout = new ObjectOutputStream(new FileOutputStream(file));
            oout.writeObject(table);
            oout.flush();
            return true;
        }
        catch (Exception e)
        {
            System.err.println("[RM] Failed to store table: " + e);
            return false;
        }
        finally
        {
            try
            {
                if (oout != null)
                    oout.close();
            }
            catch (IOException e1)
            {
            }
        }
    }

    /**
     * 加载事务日志
     * 
     * @return 事务 ID 集合
     */
    protected HashSet<Integer> loadTransactionLogs()
    {
        File xidLog = new File("data/transactions.log");
        ObjectInputStream oin = null;
        try
        {
            oin = new ObjectInputStream(new FileInputStream(xidLog));
            return (HashSet<Integer>) oin.readObject();
        }
        catch (Exception e)
        {
            return null;
        }
        finally
        {
            try
            {
                if (oin != null)
                    oin.close();
            }
            catch (IOException e1)
            {
            }
        }
    }

    /**
     * 存储事务日志
     * 
     * @param xids 事务 ID 集合
     * @return 如果成功返回 true
     */
    protected boolean storeTransactionLogs(HashSet<Integer> xids)
    {
        File xidLog = new File("data/transactions.log");
        xidLog.getParentFile().mkdirs();
        ObjectOutputStream oout = null;
        try
        {
            oout = new ObjectOutputStream(new FileOutputStream(xidLog));
            oout.writeObject(xids);
            oout.flush();
            return true;
        }
        catch (Exception e)
        {
            System.err.println("[RM] Failed to store transaction log: " + e);
            return false;
        }
        finally
        {
            try
            {
                if (oout != null)
                    oout.close();
            }
            catch (IOException e1)
            {
            }
        }
    }

    /**
     * 获取表（主表或事务表）
     * 
     * @param xid 事务 ID（-1 表示主表）
     * @param tablename 表名
     * @return RMTable 对象
     */
    protected RMTable getTable(int xid, String tablename)
    {
        Hashtable xidtables = null;
        synchronized (tables)
        {
            xidtables = (Hashtable) tables.get(new Integer(xid));
            if (xidtables == null)
            {
                xidtables = new Hashtable();
                tables.put(new Integer(xid), xidtables);
            }
        }
        
        synchronized (xidtables)
        {
            RMTable table = (RMTable) xidtables.get(tablename);
            if (table != null)
                return table;
                
            // 从磁盘加载
            String path = (xid == -1) ? "data/" + tablename : "data/" + xid + "/" + tablename;
            table = loadTable(new File(path));
            
            if (table == null)
            {
                // 创建新表
                if (xid == -1)
                {
                    table = new RMTable(tablename, null, -1, lm);
                }
                else
                {
                    table = new RMTable(tablename, getTable(tablename), xid, lm);
                }
            }
            else
            {
                // 恢复引用
                if (xid != -1)
                {
                    table.setLockManager(lm);
                    table.setParent(getTable(tablename));
                }
            }
            
            xidtables.put(tablename, table);
            return table;
        }
    }

    /**
     * 获取主表
     * 
     * @param tablename 表名
     * @return RMTable 对象
     */
    protected RMTable getTable(String tablename)
    {
        return getTable(-1, tablename);
    }

    // ========== RMI 接口实现 ==========

    public Set getTransactions() throws RemoteException
    {
        return xids;
    }

    public void setDieTime(String time) throws RemoteException
    {
        dieTime = time;
        System.out.println("[RM] Die time set to: " + time);
    }

    public boolean dieNow() throws RemoteException
    {
        try
        {
            Thread.sleep(500);
        }
        catch (InterruptedException e)
        {
        }
        System.out.println("[RM] Terminating now...");
        System.exit(1);
        return true; // 不会执行到这里
    }

    public void ping() throws RemoteException
    {
        // 空实现
    }

    public String getID() throws RemoteException
    {
        return myRMIName;
    }

    // ========== 查询操作 ==========

    public Collection query(int xid, String tablename) throws DeadlockException, InvalidTransactionException,
            RemoteException
    {
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        
        try
        {
            // 登记事务
            synchronized (xids)
            {
                xids.add(new Integer(xid));
                storeTransactionLogs(xids);
            }
            getTransactionManager().enlist(xid, this);
        }
        catch (TransactionManagerUnaccessibleException e)
        {
            throw new RemoteException(e.getLocalizedMessage(), e);
        }

        // 故障注入：AfterEnlist
        if (dieTime.equals("AfterEnlist"))
            dieNow();

        Collection result = new ArrayList();
        RMTable table = getTable(xid, tablename);
        synchronized (table)
        {
            for (Iterator iter = table.keySet().iterator(); iter.hasNext();)
            {
                Object key = iter.next();
                ResourceItem item = table.get(key);
                if (item != null && !item.isDeleted())
                {
                    table.lock(key, LockManager.READ);
                    result.add(item);
                }
            }
            if (!result.isEmpty())
            {
                storeTable(table, new File("data/" + xid + "/" + tablename));
            }
        }
        return result;
    }

    public ResourceItem query(int xid, String tablename, Object key) throws DeadlockException,
            InvalidTransactionException, RemoteException
    {
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        
        try
        {
            synchronized (xids)
            {
                xids.add(new Integer(xid));
                storeTransactionLogs(xids);
            }
            getTransactionManager().enlist(xid, this);
        }
        catch (TransactionManagerUnaccessibleException e)
        {
            throw new RemoteException(e.getLocalizedMessage(), e);
        }

        if (dieTime.equals("AfterEnlist"))
            dieNow();

        RMTable table = getTable(xid, tablename);
        ResourceItem item = table.get(key);
        if (item != null && !item.isDeleted())
        {
            table.lock(key, LockManager.READ);
            storeTable(table, new File("data/" + xid + "/" + tablename));
            return item;
        }
        return null;
    }

    public Collection query(int xid, String tablename, String indexName, Object indexVal) throws DeadlockException,
            InvalidTransactionException, InvalidIndexException, RemoteException
    {
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        
        try
        {
            synchronized (xids)
            {
                xids.add(new Integer(xid));
                storeTransactionLogs(xids);
            }
            getTransactionManager().enlist(xid, this);
        }
        catch (TransactionManagerUnaccessibleException e)
        {
            throw new RemoteException(e.getLocalizedMessage(), e);
        }

        if (dieTime.equals("AfterEnlist"))
            dieNow();

        Collection result = new ArrayList();
        RMTable table = getTable(xid, tablename);
        synchronized (table)
        {
            for (Iterator iter = table.keySet().iterator(); iter.hasNext();)
            {
                Object key = iter.next();
                ResourceItem item = table.get(key);
                if (item != null && !item.isDeleted() && item.getIndex(indexName).equals(indexVal))
                {
                    table.lock(key, LockManager.READ);
                    result.add(item);
                }
            }
            if (!result.isEmpty())
            {
                storeTable(table, new File("data/" + xid + "/" + tablename));
            }
        }
        return result;
    }

    // ========== 更新操作 ==========

    public boolean update(int xid, String tablename, Object key, ResourceItem newItem) throws DeadlockException,
            InvalidTransactionException, RemoteException
    {
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        if (!key.equals(newItem.getKey()))
            throw new IllegalArgumentException("Key mismatch");

        try
        {
            synchronized (xids)
            {
                xids.add(new Integer(xid));
                storeTransactionLogs(xids);
            }
            getTransactionManager().enlist(xid, this);
        }
        catch (TransactionManagerUnaccessibleException e)
        {
            throw new RemoteException(e.getLocalizedMessage(), e);
        }

        if (dieTime.equals("AfterEnlist"))
            dieNow();

        RMTable table = getTable(xid, tablename);
        ResourceItem item = table.get(key);
        if (item != null && !item.isDeleted())
        {
            table.lock(key, LockManager.WRITE);
            table.put(newItem);
            storeTable(table, new File("data/" + xid + "/" + tablename));
            return true;
        }
        return false;
    }

    public boolean insert(int xid, String tablename, ResourceItem newItem) throws DeadlockException,
            InvalidTransactionException, RemoteException
    {
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }

        try
        {
            synchronized (xids)
            {
                xids.add(new Integer(xid));
                storeTransactionLogs(xids);
            }
            getTransactionManager().enlist(xid, this);
        }
        catch (TransactionManagerUnaccessibleException e)
        {
            throw new RemoteException(e.getLocalizedMessage(), e);
        }

        if (dieTime.equals("AfterEnlist"))
            dieNow();

        RMTable table = getTable(xid, tablename);
        ResourceItem item = table.get(newItem.getKey());
        if (item != null && !item.isDeleted())
        {
            return false;
        }
        table.lock(newItem.getKey(), LockManager.WRITE);
        table.put(newItem);
        storeTable(table, new File("data/" + xid + "/" + tablename));
        return true;
    }

    public boolean delete(int xid, String tablename, Object key) throws DeadlockException,
            InvalidTransactionException, RemoteException
    {
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }

        try
        {
            synchronized (xids)
            {
                xids.add(new Integer(xid));
                storeTransactionLogs(xids);
            }
            getTransactionManager().enlist(xid, this);
        }
        catch (TransactionManagerUnaccessibleException e)
        {
            throw new RemoteException(e.getLocalizedMessage(), e);
        }

        if (dieTime.equals("AfterEnlist"))
            dieNow();

        RMTable table = getTable(xid, tablename);
        ResourceItem item = table.get(key);
        if (item != null && !item.isDeleted())
        {
            table.lock(key, LockManager.WRITE);
            item = (ResourceItem) item.clone();
            item.delete();
            table.put(item);
            storeTable(table, new File("data/" + xid + "/" + tablename));
            return true;
        }
        return false;
    }

    public int delete(int xid, String tablename, String indexName, Object indexVal) throws DeadlockException,
            InvalidTransactionException, InvalidIndexException, RemoteException
    {
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        
        try
        {
            synchronized (xids)
            {
                xids.add(new Integer(xid));
                storeTransactionLogs(xids);
            }
            getTransactionManager().enlist(xid, this);
        }
        catch (TransactionManagerUnaccessibleException e)
        {
            throw new RemoteException(e.getLocalizedMessage(), e);
        }

        if (dieTime.equals("AfterEnlist"))
            dieNow();

        int n = 0;
        RMTable table = getTable(xid, tablename);
        synchronized (table)
        {
            for (Iterator iter = table.keySet().iterator(); iter.hasNext();)
            {
                Object key = iter.next();
                ResourceItem item = table.get(key);
                if (item != null && !item.isDeleted() && item.getIndex(indexName).equals(indexVal))
                {
                    table.lock(key, LockManager.WRITE);
                    item = (ResourceItem) item.clone();
                    item.delete();
                    table.put(item);
                    n++;
                }
            }
            if (n > 0)
            {
                storeTable(table, new File("data/" + xid + "/" + tablename));
            }
        }
        return n;
    }

    // ========== 2PC 接口实现 ==========

    public boolean prepare(int xid) throws InvalidTransactionException, RemoteException
    {
        System.out.println("[RM] Preparing transaction " + xid);
        
        // 故障注入：BeforePrepare
        if (dieTime.equals("BeforePrepare"))
            dieNow();
            
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        
        // 故障注入：AfterPrepare
        if (dieTime.equals("AfterPrepare"))
            dieNow();
            
        System.out.println("[RM] Transaction " + xid + " prepared");
        return true;
    }

    public void commit(int xid) throws InvalidTransactionException, RemoteException
    {
        System.out.println("[RM] Committing transaction " + xid);
        
        // 故障注入：BeforeCommit
        if (dieTime.equals("BeforeCommit"))
            dieNow();
            
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        
        // 合并事务表到主表
        Hashtable xidtables = (Hashtable) tables.get(new Integer(xid));
        if (xidtables != null)
        {
            synchronized (xidtables)
            {
                for (Iterator iter = xidtables.entrySet().iterator(); iter.hasNext();)
                {
                    Map.Entry entry = (Map.Entry) iter.next();
                    RMTable xtable = (RMTable) entry.getValue();
                    RMTable table = getTable(xtable.getTablename());
                    
                    // 合并数据
                    for (Iterator iter2 = xtable.keySet().iterator(); iter2.hasNext();)
                    {
                        Object key = iter2.next();
                        ResourceItem item = xtable.get(key);
                        if (item.isDeleted())
                            table.remove(item);
                        else
                            table.put(item);
                    }
                    
                    // 持久化主表
                    if (!storeTable(table, new File("data/" + entry.getKey())))
                        throw new RemoteException("Failed to persist table");
                        
                    // 删除事务表
                    new File("data/" + xid + "/" + entry.getKey()).delete();
                }
                new File("data/" + xid).delete();
                tables.remove(new Integer(xid));
            }
        }

        // 释放所有锁
        if (!lm.unlockAll(xid))
            throw new RuntimeException("Failed to unlock");

        // 清理事务日志
        synchronized (xids)
        {
            xids.remove(new Integer(xid));
            storeTransactionLogs(xids);
        }
        
        System.out.println("[RM] Transaction " + xid + " committed");
    }

    public void abort(int xid) throws InvalidTransactionException, RemoteException
    {
        System.out.println("[RM] Aborting transaction " + xid);
        
        // 故障注入：BeforeAbort
        if (dieTime.equals("BeforeAbort"))
            dieNow();
            
        if (xid < 0)
        {
            throw new InvalidTransactionException(xid, "Xid must be positive");
        }
        
        // 删除事务表
        Hashtable xidtables = (Hashtable) tables.get(new Integer(xid));
        if (xidtables != null)
        {
            synchronized (xidtables)
            {
                for (Iterator iter = xidtables.entrySet().iterator(); iter.hasNext();)
                {
                    Map.Entry entry = (Map.Entry) iter.next();
                    new File("data/" + xid + "/" + entry.getKey()).delete();
                }
                new File("data/" + xid).delete();
                tables.remove(new Integer(xid));
            }
        }

        // 释放所有锁
        if (!lm.unlockAll(xid))
            throw new RuntimeException("Failed to unlock");

        // 清理事务日志
        synchronized (xids)
        {
            xids.remove(new Integer(xid));
            storeTransactionLogs(xids);
        }
        
        System.out.println("[RM] Transaction " + xid + " aborted");
    }
}

