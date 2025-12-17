package lockmgr;

/**
 * DeadlockException - 死锁异常
 * 
 * 功能说明：
 * - 当锁请求等待超时（超过 DEADLOCK_TIMEOUT）时抛出此异常
 * - 表示事务可能陷入死锁，应当中止
 * - 包含导致死锁的事务标识符
 * 
 * @author DDB Project Team
 */
public class DeadlockException extends Exception
{
    /** 发生死锁的事务标识符 */
    private int xid = 0;

    /**
     * 构造函数
     * 
     * @param xid 发生死锁的事务 ID
     * @param msg 详细信息
     */
    public DeadlockException(int xid, String msg)
    {
        super("The transaction " + xid + " is deadlocked:" + msg);
        this.xid = xid;
    }

    /**
     * 获取发生死锁的事务标识符
     * 
     * @return 事务 ID
     */
    int GetXId()
    {
        return xid;
    }
}

