package lockmgr;

/**
 * WaitObj - 表示等待某数据项锁的事务请求
 * 
 * 功能说明：
 * - 继承 DataObj，添加等待线程的引用
 * - 用于在 waitTable 中记录阻塞的锁请求
 * - 持有线程引用以便在锁释放时唤醒等待的线程
 * 
 * @author DDB Project Team
 */
public class WaitObj extends DataObj
{
    /** 等待的线程引用 */
    protected Thread thread = null;

    // 继承的数据成员：
    // XObj:: protected int xid;
    // TrxnObj:: protected String strData;
    // TrxnObj:: protected int lockType;

    /**
     * 默认构造函数
     */
    WaitObj()
    {
        super();
        thread = null;
    }

    /**
     * 带参数的构造函数（不含线程）
     * 
     * @param xid 事务标识符
     * @param strData 数据项名称
     * @param lockType 锁类型（READ 或 WRITE）
     */
    WaitObj(int xid, String strData, int lockType)
    {
        super(xid, strData, lockType);
        thread = null;
    }

    /**
     * 带参数的构造函数（含线程）
     * 
     * @param xid 事务标识符
     * @param strData 数据项名称
     * @param lockType 锁类型（READ 或 WRITE）
     * @param thread 等待的线程
     */
    WaitObj(int xid, String strData, int lockType, Thread thread)
    {
        super(xid, strData, lockType);
        this.thread = thread;
    }

    /**
     * 获取等待的线程
     * 
     * @return 线程引用
     */
    public Thread getThread()
    {
        return this.thread;
    }
}

