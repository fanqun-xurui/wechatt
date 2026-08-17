package com.example.wechat.utils;


import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Data
@Setter
@Getter
public class PageUtils implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 总记录数
     */
    private int total;
    /**
     * 每页记录数
     */
    private int pageSize;
    /**
     * 总页数
     */
    private int totalPage;
    /**
     * 当前页数
     */
    private int pageNum;
    /**
     * 列表数据
     */
    private List<?> list;

    /**
     * 分页
     *
     * @param list   列表数据
     * @param total   总记录数
     * @param size    每页记录数
     * @param current 当前页数
     */
    public PageUtils(List<?> list, int total, int size, int current) {
        this.list = list;
        this.total = total;
        this.pageSize = size;
        this.pageNum = current;
        this.totalPage = (int) Math.ceil((double) total / size);
    }

    /**
     * 分页
     */
    public PageUtils(IPage<?> page) {
        this.list = page.getRecords();
        this.total = (int) page.getTotal();
        this.pageSize = (int) page.getSize();
        this.pageNum = (int) page.getCurrent();
        this.totalPage = (int) page.getPages();
    }
}









