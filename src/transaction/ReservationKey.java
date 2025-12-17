package transaction;

import java.io.Serializable;

/**
 * ReservationKey - 预订主键
 * 
 * 功能说明：
 * - Reservation 表的复合主键
 * - 由 (custName, resvType, resvKey) 三元组组成
 * - 实现 equals() 和 hashCode() 用于哈希表查找
 * 
 * @author DDB Project Team
 */
public class ReservationKey implements Serializable
{
    /** 客户姓名 */
    protected String custName;

    /** 预订类型 */
    protected int resvType;

    /** 预订键 */
    protected String resvKey;

    /**
     * 构造函数
     * 
     * @param custName 客户姓名
     * @param resvType 预订类型
     * @param resvKey 预订键
     */
    public ReservationKey(String custName, int resvType, String resvKey)
    {
        this.custName = custName;
        this.resvKey = resvKey;
        this.resvType = resvType;
    }

    /**
     * 判断两个预订键是否相等
     * 
     * @param o 待比较的对象
     * @return 如果三个字段都相等返回 true
     */
    public boolean equals(Object o)
    {
        if (o == null || !(o instanceof ReservationKey))
            return false;
        if (this == o)
            return true;
        ReservationKey k = (ReservationKey) o;
        if (k.custName.equals(custName) && k.resvKey.equals(resvKey) && k.resvType == resvType)
            return true;
        return false;
    }

    /**
     * 计算哈希值
     * 
     * @return 哈希值
     */
    public int hashCode()
    {
        return custName.hashCode() + resvType + resvKey.hashCode();
    }

    /**
     * 转换为字符串表示
     * 
     * @return 字符串表示
     */
    public String toString()
    {
        StringBuffer buf = new StringBuffer("[");
        buf.append("customer=");
        buf.append(custName);
        buf.append("; type=");
        buf.append(resvType);
        buf.append("; key=");
        buf.append(resvKey);
        buf.append("]");
        return buf.toString();
    }
}

