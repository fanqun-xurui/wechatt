package com.example.wechat.service;

import java.util.List;

/** A single source of truth for public endpoint names shown in system management. */
public final class PublicApiCatalog {

    private static final Info UNKNOWN = new Info("公共接口", "未配置中文说明的公共接口。");
    private static final List<Entry> ENTRIES = List.of(
            new Entry("/public/emergencyPhone/all", "应急电话查询", "向公众返回按排序展示的应急联系电话。"),
            new Entry("/public/foundNotice/list", "失物招领公示", "分页查询待认领及近期已认领的失物信息。"),
            new Entry("/public/learnDriving/list", "学车信息查询（旧版）", "返回旧版“我要学车”服务信息，供兼容页面使用。"),
            new Entry("/public/schools/list", "驾校列表查询", "按区域、准驾车型筛选并展示已上架驾校。"),
            new Entry("/public/schools/detail/", "驾校详情查询", "查询单个驾校的联系方式、介绍、图片与准驾车型。"),
            new Entry("/public/schools/filters", "驾校筛选项查询", "返回驾校查询页面所需的区域和准驾车型筛选项。"),
            new Entry("/public/repairCar/list", "修车店列表查询", "查询已上架修车店及其基本服务信息。"),
            new Entry("/public/repairCar/detail/", "修车店详情查询", "查询单个修车店的地址、联系方式、介绍和图片。"),
            new Entry("/public/repairCar/filters", "修车店筛选项查询", "返回修车店查询页面所需的区域筛选项。"),
            new Entry("/public/rentCar/list", "租车店列表查询", "查询已上架租车店及其基本服务信息。"),
            new Entry("/public/rentCar/detail/", "租车店详情查询", "查询单个租车店的地址、联系方式、介绍和图片。"),
            new Entry("/public/rentCar/filters", "租车店筛选项查询", "返回租车店查询页面所需的区域筛选项。"),
            new Entry("/public/workNotice/list", "水运服务公告列表", "分页查询水运服务作业公告。"),
            new Entry("/public/workNotice/detail/", "水运服务公告详情", "查询单条水运服务作业公告的正文内容。"),
            new Entry("/public/station/taicangSouth", "太仓南站车位查询", "获取太仓南站停车场的实时车位数据。"),
            new Entry("/public/station/taicang", "太仓站车位查询", "获取太仓站停车场的实时车位数据。"),
            new Entry("/public/parking_space/occupancynum", "204国道服务区车位查询", "获取204国道服务区各车型与充电车位的实时占用数据。"),
            new Entry("/public/integrations/bluecard/heartbeat", "太仓站车位心跳接收", "接收蓝卡云推送的太仓站车位数据；需签名校验。"),
            new Entry("/public/page-views", "前端访问量上报", "接收公众端页面访问量统计。")
    );

    private PublicApiCatalog() {
    }

    public static Info find(String path) {
        return ENTRIES.stream()
                .filter(entry -> path != null && path.contains(entry.match()))
                .findFirst()
                .map(entry -> new Info(entry.name(), entry.description()))
                .orElse(UNKNOWN);
    }

    private record Entry(String match, String name, String description) {
    }

    public record Info(String name, String description) {
    }
}
