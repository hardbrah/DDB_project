package transaction;

/**
 * TransactionAbortedException - 事务中止异常
 * 
 * 功能说明：
 * - 当事务因某种原因中止时抛出此异常
 * - 可能原因：
 *   1. 死锁检测到，事务被强制中止
 *   2. 设备或通信故障
 *   3. 事务主动中止
 *   4. 2PC 过程中某个 RM 无法准备
 * 
 * @author DDB Project Team
 */
public class TransactionAbortedException extends Exception
{
    /**
     * 构造函数
     * 
     * @param Xid 被中止的事务 ID
     * @param msg 中止原因
     */
    public TransactionAbortedException(int Xid, String msg)
    {
        super("The transaction " + Xid + " aborted:" + msg);
    }
}

