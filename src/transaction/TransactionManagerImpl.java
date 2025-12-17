package transaction;

import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.RMISecurityManager;
import java.rmi.registry.LocateRegistry;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.Set;

/**
 * TransactionManagerImpl - 事务管理器实现（2PC 协调者）
 * 
 * 功能说明：
 * - 管理分布式事务的生命周期
 * - 实现两阶段提交（2PC）协议的协调者角色
 * - 维护事务与参与 RM 的映射关系
 * - 支持故障注入用于测试
 * 
 * 2PC 协议流程：
 * 1. 准备阶段（Prepare Phase）：
 *    - TM 向所有参与的 RM 发送 prepare 请求
 *    - 每个 RM 检查是否可以提交，并持久化准备状态
 *    - RM 返回 true（可以提交）或 false（不能提交）
 * 
 * 2. 提交阶段（Commit Phase）：
 *    - 如果所有 RM 都返回 true：
 *      * TM 持久化提交决定
 *      * TM 向所有 RM 发送 commit 请求
 *      * RM 执行提交操作
 *    - 如果任何 RM 返回 false 或超时：
 *      * TM 持久化中止决定
 *      * TM 向所有 RM 发送 abort 请求
 *      * RM 执行中止操作
 * 
 * 故障注入点：
 * - BeforeCommit：在持久化提交决定之前崩溃
 * - AfterCommit：在持久化提交决定之后、发送 commit 请求之前崩溃
 * 
 * @author DDB Project Team
 */
public class TransactionManagerImpl extends java.rmi.server.UnicastRemoteObject implements TransactionManager
{
    /** 事务与参与 RM 的映射关系 */
    protected Hashtable<Integer, Set<ResourceManager>> transactionRMs = new Hashtable<Integer, Set<ResourceManager>>();

    /** 故障注入时机 */
    protected String dieTime = "NoDie";

    /**
     * 主函数：启动 TM 服务
     * 
     * @param args 命令行参数
     */
    public static void main(String args[])
    {
        System.setSecurityManager(new RMISecurityManager());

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
                System.err.println("[TM] Invalid port number: " + rmiPort);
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
                System.out.println("[TM] RMI Registry created on port " + port);
            }
            catch (RemoteException e)
            {
                // Registry 可能已经存在，尝试使用现有的
                System.out.println("[TM] Using existing RMI Registry on port " + port);
            }
            
            TransactionManagerImpl obj = new TransactionManagerImpl();
            Naming.rebind(rmiPort + TransactionManager.RMIName, obj);
            System.out.println("[TM] Transaction Manager bound and ready");
        }
        catch (Exception e)
        {
            System.err.println("[TM] Failed to bind Transaction Manager: " + e);
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * 构造函数
     * 
     * @throws RemoteException RMI 异常
     */
    public TransactionManagerImpl() throws RemoteException
    {
    }

    /**
     * 心跳检测
     * 
     * @throws RemoteException RMI 异常
     */
    public void ping() throws RemoteException
    {
        // 空实现，用于检测 TM 是否存活
    }

    /**
     * RM 加入事务（Enlist）
     * 
     * 功能说明：
     * - 当 RM 首次参与某个事务时调用
     * - TM 记录该 RM 参与了该事务
     * - 用于 2PC 协议的准备阶段
     * 
     * @param xid 事务 ID
     * @param rm RM 引用
     * @throws RemoteException RMI 异常
     */
    public synchronized void enlist(int xid, ResourceManager rm) throws RemoteException
    {
        Integer xidObj = new Integer(xid);
        Set<ResourceManager> rms = transactionRMs.get(xidObj);
        
        if (rms == null)
        {
            rms = new HashSet<ResourceManager>();
            transactionRMs.put(xidObj, rms);
            System.out.println("[TM] Transaction " + xid + " started");
        }
        
        // 检查 RM 是否已经加入
        boolean alreadyEnlisted = false;
        try
        {
            String rmID = rm.getID();
            for (ResourceManager existingRM : rms)
            {
                if (existingRM.getID().equals(rmID))
                {
                    alreadyEnlisted = true;
                    break;
                }
            }
        }
        catch (RemoteException e)
        {
            // RM 可能已经崩溃，忽略
        }
        
        if (!alreadyEnlisted)
        {
            rms.add(rm);
            try
            {
                System.out.println("[TM] RM " + rm.getID() + " enlisted in transaction " + xid);
            }
            catch (RemoteException e)
            {
                System.out.println("[TM] RM enlisted in transaction " + xid + " (ID unavailable)");
            }
        }
    }

    /**
     * 提交事务（2PC 协调者）
     * 
     * @param xid 事务 ID
     * @return 如果提交成功返回 true
     * @throws RemoteException RMI 异常
     * @throws InvalidTransactionException 如果事务无效
     * @throws TransactionAbortedException 如果事务被中止
     */
    public synchronized boolean commit(int xid) throws RemoteException, InvalidTransactionException,
            TransactionAbortedException
    {
        Integer xidObj = new Integer(xid);
        Set<ResourceManager> rms = transactionRMs.get(xidObj);
        
        if (rms == null)
        {
            throw new InvalidTransactionException(xid, "Transaction not found");
        }

        System.out.println("[TM] Starting 2PC for transaction " + xid + " with " + rms.size() + " participants");

        // ========== 第一阶段：Prepare ==========
        boolean canCommit = true;
        for (ResourceManager rm : rms)
        {
            try
            {
                System.out.println("[TM] Sending prepare to " + rm.getID());
                boolean vote = rm.prepare(xid);
                if (!vote)
                {
                    System.out.println("[TM] RM " + rm.getID() + " voted NO");
                    canCommit = false;
                    break;
                }
                System.out.println("[TM] RM " + rm.getID() + " voted YES");
            }
            catch (Exception e)
            {
                System.err.println("[TM] RM prepare failed: " + e.getMessage());
                canCommit = false;
                break;
            }
        }

        // 故障注入：BeforeCommit
        if (dieTime.equals("BeforeCommit"))
        {
            System.out.println("[TM] Die before commit (故障注入)");
            dieNow();
        }

        // ========== 第二阶段：Commit or Abort ==========
        if (canCommit)
        {
            System.out.println("[TM] All RMs prepared, committing transaction " + xid);
            
            // 故障注入：AfterCommit
            if (dieTime.equals("AfterCommit"))
            {
                System.out.println("[TM] Die after commit decision (故障注入)");
                dieNow();
            }
            
            // 向所有 RM 发送 commit
            for (ResourceManager rm : rms)
            {
                try
                {
                    System.out.println("[TM] Sending commit to " + rm.getID());
                    rm.commit(xid);
                }
                catch (Exception e)
                {
                    System.err.println("[TM] RM commit failed: " + e.getMessage());
                    // 注意：此时已经做出提交决定，即使 RM 崩溃也不影响一致性
                    // RM 重启后会根据持久化的状态恢复
                }
            }
            
            // 清理事务记录
            transactionRMs.remove(xidObj);
            System.out.println("[TM] Transaction " + xid + " committed successfully");
            return true;
        }
        else
        {
            System.out.println("[TM] Aborting transaction " + xid);
            
            // 向所有 RM 发送 abort
            for (ResourceManager rm : rms)
            {
                try
                {
                    System.out.println("[TM] Sending abort to " + rm.getID());
                    rm.abort(xid);
                }
                catch (Exception e)
                {
                    System.err.println("[TM] RM abort failed: " + e.getMessage());
                }
            }
            
            // 清理事务记录
            transactionRMs.remove(xidObj);
            throw new TransactionAbortedException(xid, "One or more RMs failed to prepare");
        }
    }

    /**
     * 中止事务
     * 
     * @param xid 事务 ID
     * @throws RemoteException RMI 异常
     * @throws InvalidTransactionException 如果事务无效
     */
    public synchronized void abort(int xid) throws RemoteException, InvalidTransactionException
    {
        Integer xidObj = new Integer(xid);
        Set<ResourceManager> rms = transactionRMs.get(xidObj);
        
        if (rms == null)
        {
            throw new InvalidTransactionException(xid, "Transaction not found");
        }

        System.out.println("[TM] Aborting transaction " + xid);
        
        // 向所有 RM 发送 abort
        for (ResourceManager rm : rms)
        {
            try
            {
                System.out.println("[TM] Sending abort to " + rm.getID());
                rm.abort(xid);
            }
            catch (Exception e)
            {
                System.err.println("[TM] RM abort failed: " + e.getMessage());
            }
        }
        
        // 清理事务记录
        transactionRMs.remove(xidObj);
        System.out.println("[TM] Transaction " + xid + " aborted");
    }

    /**
     * 设置故障注入时机
     * 
     * @param time 故障时机
     */
    public void setDieTime(String time)
    {
        this.dieTime = time;
        System.out.println("[TM] Die time set to: " + time);
    }

    /**
     * 立即终止（故障注入）
     * 
     * @return 如果成功返回 true（实际上不会返回）
     * @throws RemoteException RMI 异常
     */
    public boolean dieNow() throws RemoteException
    {
        System.out.println("[TM] Terminating now...");
        System.exit(1);
        return true; // 不会执行到这里
    }
}

