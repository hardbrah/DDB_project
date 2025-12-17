package transaction;

import java.io.Serializable;

/**
 * Flight - 航班资源项
 * 
 * 对应表：FLIGHTS(flightNum, price, numSeats, numAvail)
 * 
 * 字段说明：
 * - flightNum：航班号（主键）
 * - price：座位价格
 * - numSeats：总座位数
 * - numAvail：可用座位数
 * 
 * @author DDB Project Team
 */
public class Flight implements ResourceItem, Serializable
{
    /** 航班号（主键） */
    protected String flightNum;

    /** 座位价格 */
    protected int price;

    /** 总座位数 */
    protected int numSeats;

    /** 可用座位数 */
    protected int numAvail;

    /** 逻辑删除标记 */
    protected boolean isDeleted = false;

    /**
     * 构造函数
     * 
     * @param flightNum 航班号
     * @param price 座位价格
     * @param numSeats 总座位数
     * @param numAvail 可用座位数
     */
    public Flight(String flightNum, int price, int numSeats, int numAvail)
    {
        this.flightNum = flightNum;
        this.price = price;
        this.numSeats = numSeats;
        this.numAvail = numAvail;
    }

    /**
     * 获取列名数组
     * 
     * @return 列名数组
     */
    public String[] getColumnNames()
    {
        return new String[] { "flightNum", "price", "numSeats", "numAvail" };
    }

    /**
     * 获取列值数组
     * 
     * @return 列值数组
     */
    public String[] getColumnValues()
    {
        return new String[] { flightNum, String.valueOf(price), String.valueOf(numSeats), String.valueOf(numAvail) };
    }

    /**
     * 按索引名称获取索引值
     * 目前航班表不支持额外索引
     * 
     * @param indexName 索引名称
     * @return 索引值
     * @throws InvalidIndexException 总是抛出（不支持索引查询）
     */
    public Object getIndex(String indexName) throws InvalidIndexException
    {
        throw new InvalidIndexException(indexName);
    }

    /**
     * 获取主键
     * 
     * @return 航班号
     */
    public Object getKey()
    {
        return flightNum;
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
        Flight f = new Flight(flightNum, price, numSeats, numAvail);
        f.isDeleted = this.isDeleted;
        return f;
    }

    // Getter 和 Setter 方法

    public String getFlightNum()
    {
        return flightNum;
    }

    public int getPrice()
    {
        return price;
    }

    public void setPrice(int price)
    {
        this.price = price;
    }

    public int getNumSeats()
    {
        return numSeats;
    }

    public void setNumSeats(int numSeats)
    {
        this.numSeats = numSeats;
    }

    public int getNumAvail()
    {
        return numAvail;
    }

    public void setNumAvail(int numAvail)
    {
        this.numAvail = numAvail;
    }

    @Override
    public String toString()
    {
        return "Flight[" + flightNum + ", price=" + price + ", seats=" + numSeats + ", avail=" + numAvail + "]";
    }
}

