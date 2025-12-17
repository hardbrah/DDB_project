package transaction;

import java.io.Serializable;

/**
 * Hotel - 酒店资源项
 * 
 * 对应表：HOTELS(location, price, numRooms, numAvail)
 * 
 * 字段说明：
 * - location：地点（主键）
 * - price：房间价格
 * - numRooms：总房间数
 * - numAvail：可用房间数
 * 
 * 假设：每个地点只有一个酒店
 * 
 * @author DDB Project Team
 */
public class Hotel implements ResourceItem, Serializable
{
    /** 地点（主键） */
    protected String location;

    /** 房间价格 */
    protected int price;

    /** 总房间数 */
    protected int numRooms;

    /** 可用房间数 */
    protected int numAvail;

    /** 逻辑删除标记 */
    protected boolean isDeleted = false;

    /**
     * 构造函数
     * 
     * @param location 地点
     * @param price 房间价格
     * @param numRooms 总房间数
     * @param numAvail 可用房间数
     */
    public Hotel(String location, int price, int numRooms, int numAvail)
    {
        this.location = location;
        this.price = price;
        this.numRooms = numRooms;
        this.numAvail = numAvail;
    }

    /**
     * 获取列名数组
     * 
     * @return 列名数组
     */
    public String[] getColumnNames()
    {
        return new String[] { "location", "price", "numRooms", "numAvail" };
    }

    /**
     * 获取列值数组
     * 
     * @return 列值数组
     */
    public String[] getColumnValues()
    {
        return new String[] { location, String.valueOf(price), String.valueOf(numRooms), String.valueOf(numAvail) };
    }

    /**
     * 按索引名称获取索引值
     * 目前酒店表不支持额外索引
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
     * @return 地点
     */
    public Object getKey()
    {
        return location;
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
        Hotel h = new Hotel(location, price, numRooms, numAvail);
        h.isDeleted = this.isDeleted;
        return h;
    }

    // Getter 和 Setter 方法

    public String getLocation()
    {
        return location;
    }

    public int getPrice()
    {
        return price;
    }

    public void setPrice(int price)
    {
        this.price = price;
    }

    public int getNumRooms()
    {
        return numRooms;
    }

    public void setNumRooms(int numRooms)
    {
        this.numRooms = numRooms;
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
        return "Hotel[" + location + ", price=" + price + ", rooms=" + numRooms + ", avail=" + numAvail + "]";
    }
}

