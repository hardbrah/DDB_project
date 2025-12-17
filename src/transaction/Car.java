package transaction;

import java.io.Serializable;

/**
 * Car - 租车资源项
 * 
 * 对应表：CARS(location, price, numCars, numAvail)
 * 
 * 字段说明：
 * - location：地点（主键）
 * - price：租车价格
 * - numCars：总车辆数
 * - numAvail：可用车辆数
 * 
 * 假设：每个地点只有一个租车行
 * 
 * @author DDB Project Team
 */
public class Car implements ResourceItem, Serializable
{
    /** 地点（主键） */
    protected String location;

    /** 租车价格 */
    protected int price;

    /** 总车辆数 */
    protected int numCars;

    /** 可用车辆数 */
    protected int numAvail;

    /** 逻辑删除标记 */
    protected boolean isDeleted = false;

    /**
     * 构造函数
     * 
     * @param location 地点
     * @param price 租车价格
     * @param numCars 总车辆数
     * @param numAvail 可用车辆数
     */
    public Car(String location, int price, int numCars, int numAvail)
    {
        this.location = location;
        this.price = price;
        this.numCars = numCars;
        this.numAvail = numAvail;
    }

    /**
     * 获取列名数组
     * 
     * @return 列名数组
     */
    public String[] getColumnNames()
    {
        return new String[] { "location", "price", "numCars", "numAvail" };
    }

    /**
     * 获取列值数组
     * 
     * @return 列值数组
     */
    public String[] getColumnValues()
    {
        return new String[] { location, String.valueOf(price), String.valueOf(numCars), String.valueOf(numAvail) };
    }

    /**
     * 按索引名称获取索引值
     * 目前租车表不支持额外索引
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
        Car c = new Car(location, price, numCars, numAvail);
        c.isDeleted = this.isDeleted;
        return c;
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

    public int getNumCars()
    {
        return numCars;
    }

    public void setNumCars(int numCars)
    {
        this.numCars = numCars;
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
        return "Car[" + location + ", price=" + price + ", cars=" + numCars + ", avail=" + numAvail + "]";
    }
}

