-- ----------------------------
-- 固定资产管理（fas-fixManage 模块）
-- 说明：资产类型与资产类别关联：
--       IT类   -> 办公设备类/服务器类/基础设施类
--       非IT类 -> 办公家具/运输设备/文体宣传
--       前端下拉按类别过滤，后端入库时对类别与类型不匹配的数据统一置空。
-- ----------------------------

-- ----------------------------
-- 1、固定资产信息表
-- ----------------------------
drop table if exists fas_asset_info;
create table fas_asset_info (
  asset_id          bigint(20)      not null auto_increment    comment '资产ID',
  org_name          varchar(64)     default ''                 comment '所属机构',
  location          varchar(64)     default ''                 comment '位置',
  asset_category    varchar(32)     default ''                 comment '资产类别（IT类 非IT类）',
  asset_type        varchar(32)     default null               comment '资产类型（IT类：办公设备类 服务器类 基础设施类；非IT类：办公家具 运输设备 文体宣传）',
  asset_name        varchar(128)    default ''                 comment '资产名称',
  asset_code        varchar(64)     default ''                 comment '资产编号',
  brand_model       varchar(128)    default null               comment '厂牌型号',
  purchase_date     date            default null               comment '采购日期',
  purchase_price    decimal(12,2)   default null               comment '采购价格',
  original_value    decimal(12,2)   default null               comment '资产原值',
  asset_status      varchar(32)     default ''                 comment '资产状态（在用 闲置 维修中 待报废 已报废）',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  update_by         varchar(64)     default ''                 comment '更新者',
  update_time       datetime                                   comment '更新时间',
  remark            varchar(500)    default null               comment '备注',
  primary key (asset_id),
  unique key uk_fas_asset_code (asset_code)
) engine=innodb auto_increment=1 comment = '固定资产信息表';

-- ----------------------------
-- 2、字典类型
-- ----------------------------
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('固定资产所属机构', 'fas_asset_org',      '0', 'admin', sysdate(), '固定资产所属机构列表');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('固定资产位置',     'fas_asset_location', '0', 'admin', sysdate(), '固定资产位置列表');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('固定资产类别',     'fas_asset_category', '0', 'admin', sysdate(), '固定资产类别列表');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('固定资产类型',     'fas_asset_type',     '0', 'admin', sysdate(), '固定资产类型列表（IT类、非IT类分别维护）');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('固定资产状态',     'fas_asset_status',   '0', 'admin', sysdate(), '固定资产状态列表');

-- ----------------------------
-- 3、字典数据
-- ----------------------------
-- 所属机构
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '总部', '总部', 'fas_asset_org', '', 'primary', 'Y', '0', 'admin', sysdate(), '所属机构-总部');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '丹东', '丹东', 'fas_asset_org', '', 'primary', 'N', '0', 'admin', sysdate(), '所属机构-丹东');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '铁岭', '铁岭', 'fas_asset_org', '', 'primary', 'N', '0', 'admin', sysdate(), '所属机构-铁岭');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '盘锦', '盘锦', 'fas_asset_org', '', 'primary', 'N', '0', 'admin', sysdate(), '所属机构-盘锦');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '锦州', '锦州', 'fas_asset_org', '', 'primary', 'N', '0', 'admin', sysdate(), '所属机构-锦州');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (6, '鞍山', '鞍山', 'fas_asset_org', '', 'primary', 'N', '0', 'admin', sysdate(), '所属机构-鞍山');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (7, '抚顺', '抚顺', 'fas_asset_org', '', 'primary', 'N', '0', 'admin', sysdate(), '所属机构-抚顺');

-- 位置
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '银河机房', '银河机房', 'fas_asset_location', '', 'primary', 'Y', '0', 'admin', sysdate(), '位置-银河机房');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '嘉里总部', '嘉里总部', 'fas_asset_location', '', 'primary', 'N', '0', 'admin', sysdate(), '位置-嘉里总部');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '丹东中支', '丹东中支', 'fas_asset_location', '', 'primary', 'N', '0', 'admin', sysdate(), '位置-丹东中支');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '铁岭中支', '铁岭中支', 'fas_asset_location', '', 'primary', 'N', '0', 'admin', sysdate(), '位置-铁岭中支');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '盘锦中支', '盘锦中支', 'fas_asset_location', '', 'primary', 'N', '0', 'admin', sysdate(), '位置-盘锦中支');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (6, '锦州中支', '锦州中支', 'fas_asset_location', '', 'primary', 'N', '0', 'admin', sysdate(), '位置-锦州中支');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (7, '鞍山中支', '鞍山中支', 'fas_asset_location', '', 'primary', 'N', '0', 'admin', sysdate(), '位置-鞍山中支');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (8, '抚顺中支', '抚顺中支', 'fas_asset_location', '', 'primary', 'N', '0', 'admin', sysdate(), '位置-抚顺中支');

-- 资产类别
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '非IT类', '非IT类', 'fas_asset_category', '', 'info', 'N', '0', 'admin', sysdate(), '资产类别-非IT类');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, 'IT类', 'IT类', 'fas_asset_category', '', 'primary', 'Y', '0', 'admin', sysdate(), '资产类别-IT类');

-- 资产类型（IT类：1-3；非IT类：4-6）
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '办公设备类', '办公设备类', 'fas_asset_type', '', 'primary', 'N', '0', 'admin', sysdate(), '资产类型-办公设备类');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '服务器类', '服务器类', 'fas_asset_type', '', 'primary', 'N', '0', 'admin', sysdate(), '资产类型-服务器类');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '基础设施类', '基础设施类', 'fas_asset_type', '', 'primary', 'N', '0', 'admin', sysdate(), '资产类型-基础设施类');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '办公家具', '办公家具', 'fas_asset_type', '', 'warning', 'N', '0', 'admin', sysdate(), '资产类型-办公家具');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '运输设备', '运输设备', 'fas_asset_type', '', 'warning', 'N', '0', 'admin', sysdate(), '资产类型-运输设备');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (6, '文体宣传', '文体宣传', 'fas_asset_type', '', 'warning', 'N', '0', 'admin', sysdate(), '资产类型-文体宣传');

-- 资产状态
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '在用', '在用', 'fas_asset_status', '', 'success', 'Y', '0', 'admin', sysdate(), '资产状态-在用');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '闲置', '闲置', 'fas_asset_status', '', 'info', 'N', '0', 'admin', sysdate(), '资产状态-闲置');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '维修中', '维修中', 'fas_asset_status', '', 'warning', 'N', '0', 'admin', sysdate(), '资产状态-维修中');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '待报废', '待报废', 'fas_asset_status', '', 'danger', 'N', '0', 'admin', sysdate(), '资产状态-待报废');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '已报废', '已报废', 'fas_asset_status', '', 'info', 'N', '0', 'admin', sysdate(), '资产状态-已报废');

-- ----------------------------
-- 4、菜单
-- ----------------------------
insert into sys_menu values('2000', '固定资产',   '0',    '5', 'fixmanage', null,                    '', '', 1, 0, 'M', '0', '0', '',                     'shopping', 'admin', sysdate(), '', null, '固定资产管理目录');
insert into sys_menu values('2001', '资产管理',   '2000', '1', 'asset',     'fixmanage/asset/index', '', '', 1, 0, 'C', '0', '0', 'fixmanage:asset:list',   'table',    'admin', sysdate(), '', null, '固定资产管理菜单');
insert into sys_menu values('2002', '资产查询',   '2001', '1', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:asset:query',  '#',        'admin', sysdate(), '', null, '');
insert into sys_menu values('2003', '资产新增',   '2001', '2', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:asset:add',    '#',        'admin', sysdate(), '', null, '');
insert into sys_menu values('2004', '资产修改',   '2001', '3', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:asset:edit',   '#',        'admin', sysdate(), '', null, '');
insert into sys_menu values('2005', '资产删除',   '2001', '4', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:asset:remove', '#',        'admin', sysdate(), '', null, '');
insert into sys_menu values('2006', '资产导入',   '2001', '5', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:asset:import', '#',        'admin', sysdate(), '', null, '');
insert into sys_menu values('2007', '资产导出',   '2001', '6', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:asset:export', '#',        'admin', sysdate(), '', null, '');
insert into sys_menu values('2008', '资产统计',   '2000', '2', 'assetStat', 'fixmanage/asset/stat/index', '', '', 1, 0, 'C', '0', '0', 'fixmanage:assetStat:list', 'chart', 'admin', sysdate(), '', null, '固定资产统计报表');
insert into sys_menu values('2009', '统计导出',   '2008', '1', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:assetStat:export', '#',     'admin', sysdate(), '', null, '');
insert into sys_menu values('2010', '资产图表统计', '2000', '3', 'assetStatChart', 'fixmanage/asset/stat/chart/index', '', '', 1, 0, 'C', '0', '0', 'fixmanage:assetStat:list', 'chart', 'admin', sysdate(), '', null, '固定资产图表统计报表');
insert into sys_menu values('2011', '图表导出',   '2010', '1', '',          '',                      '', '', 1, 0, 'F', '0', '0', 'fixmanage:assetStat:export', '#',     'admin', sysdate(), '', null, '');
