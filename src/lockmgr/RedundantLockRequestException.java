package lockmgr;

/**
 * RedundantLockRequestException - 冗余锁请求异常
 * 
 * 功能说明：
 * - 当事务请求其已经持有的锁时抛出此异常
 * - 例如：事务已持有 READ 锁又请求 READ 锁
 * - 或者：事务已持有 WRITE 锁又请求 WRITE 锁
 * - 此异常在 LockManager 内部处理，通常不会向上层传播
 * 
 * @author DDB Project Team
 */
public class RedundantLockRequestException extends Exception
{
    /** 发起冗余请求的事务标识符 */
    protected int xid = 0;

    /**
     * 构造函数
     * 
     * @param xid 发起冗余请求的事务 ID
     * @param msg 详细信息
     */
    public RedundantLockRequestException(int xid, String msg)
    {
        super(msg);
        this.xid = xid;
    }

    /**
     * 获取发起冗余请求的事务标识符
     * 
     * @return 事务 ID
     */
    public int getXId()
    {
        return this.xid;
    }
}

