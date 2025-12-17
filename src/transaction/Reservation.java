package transaction;

import java.io.Serializable;

/**
 * Reservation - 预订资源项
 * 
 * 对应表：RESERVATIONS(custName, resvType, resvKey)
 * 
 * 字段说明：
 * - custName：客户姓名
 * - resvType：预订类型（1=航班, 2=酒店, 3=租车）
 * - resvKey：预订键（航班号或地点）
 * 
 * 主键：(custName, resvType, resvKey) 三元组
 * 索引：支持按 custName 查询
 * 
 * @author DDB Project Team
 */
public class Reservation implements ResourceItem, Serializable
{
    /** 索引名称：客户姓名 */
    public static final String INDEX_CUSTNAME = "custName";

    /** 预订类型：航班 */
    public static final int RESERVATION_TYPE_FLIGHT = 1;

    /** 预订类型：酒店 */
    public static final int RESERVATION_TYPE_HOTEL = 2;

    /** 预订类型：租车 */
    public static final int RESERVATION_TYPE_CAR = 3;

    /** 客户姓名 */
    protected String custName;

    /** 预订类型 */
    protected int resvType;

    /** 预订键（航班号或地点） */
    protected String resvKey;

    /** 逻辑删除标记 */
    protected boolean isDeleted = false;

    /**
     * 构造函数
     * 
     * @param custName 客户姓名
     * @param resvType 预订类型
     * @param resvKey 预订键
     */
    public Reservation(String custName, int resvType, String resvKey)
    {
        this.custName = custName;
        this.resvType = resvType;
        this.resvKey = resvKey;
    }

    /**
     * 获取列名数组
     * 
     * @return 列名数组
     */
    public String[] getColumnNames()
    {
        return new String[] { "custName", "resvType", "resvKey" };
    }

    /**
     * 获取列值数组
     * 
     * @return 列值数组
     */
    public String[] getColumnValues()
    {
        return new String[] { custName, String.valueOf(resvType), resvKey };
    }

    /**
     * 按索引名称获取索引值
     * 支持按 custName 索引查询
     * 
     * @param indexName 索引名称
     * @return 索引值
     * @throws InvalidIndexException 如果索引不存在
     */
    public Object getIndex(String indexName) throws InvalidIndexException
    {
        if (indexName.equals(INDEX_CUSTNAME))
            return custName;
        else
            throw new InvalidIndexException(indexName);
    }

    /**
     * 获取主键
     * 
     * @return ReservationKey 对象
     */
    public Object getKey()
    {
        return new ReservationKey(custName, resvType, resvKey);
    }

    /**
     * 检查是否已被逻辑删除
     * 
     * @return 如果已删除返回 true
     */
    public boolean isDeleted()
    {
        return isDeleted;
    }

    /**
     * 标记为逻辑删除
     */
    public void delete()
    {
        isDeleted = true;
    }

    /**
     * 克隆对象
     * 
     * @return 克隆后的对象
     */
    public Object clone()
    {
        Reservation r = new Reservation(custName, resvType, resvKey);
        r.isDeleted = this.isDeleted;
        return r;
    }

    // Getter 方法

    public String getCustName()
    {
        return custName;
    }

    public int getResvType()
    {
        return resvType;
    }

    public String getResvKey()
    {
        return resvKey;
    }

    @Override
    public String toString()
    {
        String type = "";
        switch (resvType)
        {
        case RESERVATION_TYPE_FLIGHT:
            type = "Flight";
            break;
        case RESERVATION_TYPE_HOTEL:
            type = "Hotel";
            break;
        case RESERVATION_TYPE_CAR:
            type = "Car";
            break;
        }
        return "Reservation[" + custName + ", " + type + ", " + resvKey + "]";
    }
}

