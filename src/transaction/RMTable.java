package transaction;

import java.io.Serializable;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import lockmgr.DeadlockException;
import lockmgr.LockManager;

/**
 * RMTable - 资源管理器表（支持 Shadow Paging）
 * 
 * 功能说明：
 * - 管理一张表的数据（主表或事务表）
 * - 支持 Shadow Paging：事务表继承自主表，只存储增量
 * - 记录已加锁的键，用于故障恢复时重新加锁
 * - 实现序列化，支持持久化到磁盘
 * 
 * 数据结构：
 * - table：本地增量数据（key -> ResourceItem）
 * - parent：父表指针（事务表指向主表）
 * - locks：已加锁的键（key -> lockType）
 * - lm：锁管理器引用（transient，不序列化）
 * 
 * Shadow Paging 机制：
 * - 主表：xid = -1，parent = null
 * - 事务表：xid > 0，parent = 主表
 * - 事务表的 get() 操作会先查本地，再查父表
 * - 事务表的 put() 只写本地（不影响主表）
 * - commit 时将事务表合并到主表
 * - abort 时直接丢弃事务表
 * 
 * @author DDB Project Team
 */
public class RMTable implements Serializable
{
    /** 本地增量数据 */
    protected Hashtable table = new Hashtable();

    /** 父表（主表），transient 表示不序列化 */
    transient protected RMTable parent;

    /** 已加锁的键 */
    protected Hashtable locks = new Hashtable();

    /** 锁管理器，transient 表示不序列化 */
    transient protected LockManager lm;

    /** 表名 */
    protected String tablename;

    /** 事务 ID（-1 表示主表） */
    protected int xid;

    /**
     * 构造函数
     * 
     * @param tablename 表名
     * @param parent 父表（主表为 null）
     * @param xid 事务 ID（主表为 -1）
     * @param lm 锁管理器
     */
    public RMTable(String tablename, RMTable parent, int xid, LockManager lm)
    {
        this.xid = xid;
        this.tablename = tablename;
        this.parent = parent;
        this.lm = lm;
    }

    /**
     * 设置锁管理器（用于反序列化后恢复）
     * 
     * @param lm 锁管理器
     */
    public void setLockManager(LockManager lm)
    {
        this.lm = lm;
    }

    /**
     * 设置父表（用于反序列化后恢复）
     * 
     * @param parent 父表
     */
    public void setParent(RMTable parent)
    {
        this.parent = parent;
    }

    /**
     * 获取表名
     * 
     * @return 表名
     */
    public String getTablename()
    {
        return tablename;
    }

    /**
     * 重新加锁（用于故障恢复）
     * 
     * 功能说明：
     * - 在 RM 重启后，从磁盘加载事务表
     * - 需要根据 locks 记录重新获取锁
     * - 确保事务的隔离性得以恢复
     * 
     * @throws DeadlockException 如果加锁失败
     */
    public void relockAll() throws DeadlockException
    {
        for (Iterator iter = locks.entrySet().iterator(); iter.hasNext();)
        {
            Map.Entry entry = (Map.Entry) iter.next();
            String lockName = tablename + ":" + entry.getKey().toString();
            int lockType = ((Integer) entry.getValue()).intValue();
            
            if (!lm.lock(xid, lockName, lockType))
            {
                throw new RuntimeException("Failed to relock: " + lockName);
            }
        }
    }

    /**
     * 对键加锁
     * 
     * @param key 键
     * @param lockType 锁类型（READ 或 WRITE）
     * @throws DeadlockException 如果检测到死锁
     */
    public void lock(Object key, int lockType) throws DeadlockException
    {
        String lockName = tablename + ":" + key.toString();
        if (!lm.lock(xid, lockName, lockType))
        {
            throw new RuntimeException("Failed to lock: " + lockName);
        }
        locks.put(key, new Integer(lockType));
    }

    /**
     * 获取数据项
     * 
     * 功能说明：
     * - 先查本地表（增量）
     * - 如果本地没有，再查父表（主表）
     * - 实现 Shadow Paging 的读取语义
     * 
     * @param key 键
     * @return 数据项，如果不存在返回 null
     */
    public ResourceItem get(Object key)
    {
        ResourceItem item = (ResourceItem) table.get(key);
        if (item == null && parent != null)
        {
            item = parent.get(key);
        }
        return item;
    }

    /**
     * 写入数据项
     * 
     * 功能说明：
     * - 只写入本地表（增量）
     * - 不影响父表（主表）
     * - 实现 Shadow Paging 的写入语义
     * 
     * @param item 数据项
     */
    public void put(ResourceItem item)
    {
        table.put(item.getKey(), item);
    }

    /**
     * 删除数据项
     * 
     * @param item 数据项
     */
    public void remove(ResourceItem item)
    {
        table.remove(item.getKey());
    }

    /**
     * 获取所有键的集合
     * 
     * 功能说明：
     * - 合并父表和本地表的键集合
     * - 用于遍历表中的所有数据项
     * 
     * @return 键集合
     */
    public Set keySet()
    {
        Hashtable t = new Hashtable();
        if (parent != null)
        {
            t.putAll(parent.table);
        }
        t.putAll(table);
        return t.keySet();
    }
}

