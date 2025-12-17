package lockmgr;

import java.util.Date;

/**
 * TimeObj - 记录事务开始等待锁的时间戳
 * 
 * 功能说明：
 * - 继承 XObj，添加时间戳信息
 * - 用于在 stampTable 中记录每个事务的等待起始时间
 * - 支持基于超时的死锁检测机制
 * 
 * @author DDB Project Team
 */
public class TimeObj extends XObj
{
    /** 时间戳 */
    private Date date = new Date();

    // 继承的数据成员：
    // XObj:: protected int xid;

    /**
     * 默认构造函数
     */
    TimeObj()
    {
        super();
    }

    /**
     * 带参数的构造函数
     * 
     * @param xid 事务标识符
     */
    TimeObj(int xid)
    {
        super(xid);
    }

    /**
     * 获取时间戳（毫秒）
     * 
     * @return 自 1970-01-01 00:00:00 以来的毫秒数
     */
    public long getTime()
    {
        return date.getTime();
    }
}

