package transaction;

import java.io.Serializable;

/**
 * Customer - 客户资源项
 * 
 * 对应表：CUSTOMERS(custName)
 * 
 * 字段说明：
 * - custName：客户姓名（主键）
 * 
 * @author DDB Project Team
 */
public class Customer implements ResourceItem, Serializable
{
    /** 客户姓名（主键） */
    protected String custName;

    /** 逻辑删除标记 */
    protected boolean isDeleted = false;

    /**
     * 构造函数
     * 
     * @param custName 客户姓名
     */
    public Customer(String custName)
    {
        this.custName = custName;
    }

    /**
     * 获取列名数组
     * 
     * @return 列名数组
     */
    public String[] getColumnNames()
    {
        return new String[] { "custName" };
    }

    /**
     * 获取列值数组
     * 
     * @return 列值数组
     */
    public String[] getColumnValues()
    {
        return new String[] { custName };
    }

    /**
     * 按索引名称获取索引值
     * 目前客户表不支持额外索引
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
     * @return 客户姓名
     */
    public Object getKey()
    {
        return custName;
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
        Customer c = new Customer(custName);
        c.isDeleted = this.isDeleted;
        return c;
    }

    // Getter 方法

    public String getCustName()
    {
        return custName;
    }

    @Override
    public String toString()
    {
        return "Customer[" + custName + "]";
    }
}

