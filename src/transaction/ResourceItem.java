package transaction;

import java.io.Serializable;

/**
 * ResourceItem - 资源项接口（表中的一行数据）
 * 
 * 功能说明：
 * - 定义资源表行的通用接口
 * - 支持序列化（用于持久化）
 * - 支持克隆（用于 Shadow Paging）
 * - 支持逻辑删除（标记删除而不是物理删除）
 * - 支持按索引查询
 * 
 * @author DDB Project Team
 */
public interface ResourceItem extends Cloneable, Serializable
{
    /**
     * 获取列名数组
     * 
     * @return 列名数组
     */
    public String[] getColumnNames();

    /**
     * 获取列值数组
     * 
     * @return 列值数组（与列名对应）
     */
    public String[] getColumnValues();

    /**
     * 按索引名称获取索引值
     * 
     * @param indexName 索引名称
     * @return 索引值
     * @throws InvalidIndexException 如果索引不存在
     */
    public Object getIndex(String indexName) throws InvalidIndexException;

    /**
     * 获取主键
     * 
     * @return 主键对象
     */
    public Object getKey();

    /**
     * 检查是否已被逻辑删除
     * 
     * @return 如果已删除返回 true，否则返回 false
     */
    public boolean isDeleted();

    /**
     * 标记为逻辑删除
     */
    public void delete();

    /**
     * 克隆对象
     * 
     * @return 克隆后的对象
     */
    public Object clone();
}

