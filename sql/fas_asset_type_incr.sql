-- ----------------------------
-- 固定资产管理：增量字典（在已执行过 fas_asset.sql 的现有库上执行）
-- 内容：为 fas_asset_type 增加非IT类的 办公家具、运输设备、文体宣传
-- 说明：使用 where not exists 保证可重复执行，不会产生重复字典项
-- 执行后请刷新字典缓存（系统管理 -> 字典管理 -> 刷新缓存），否则页面仍显示旧选项
-- ----------------------------
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 4, '办公家具', '办公家具', 'fas_asset_type', '', 'warning', 'N', '0', 'admin', sysdate(), '资产类型-办公家具' from dual
where not exists (select 1 from sys_dict_data where dict_type = 'fas_asset_type' and dict_value = '办公家具');

insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 5, '运输设备', '运输设备', 'fas_asset_type', '', 'warning', 'N', '0', 'admin', sysdate(), '资产类型-运输设备' from dual
where not exists (select 1 from sys_dict_data where dict_type = 'fas_asset_type' and dict_value = '运输设备');

insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 6, '文体宣传', '文体宣传', 'fas_asset_type', '', 'warning', 'N', '0', 'admin', sysdate(), '资产类型-文体宣传' from dual
where not exists (select 1 from sys_dict_data where dict_type = 'fas_asset_type' and dict_value = '文体宣传');

-- 可选：同步资产类型字段注释（不改变字段类型，仅更新注释）
-- alter table fas_asset_info modify column asset_type varchar(32) default null comment '资产类型（IT类：办公设备类 服务器类 基础设施类；非IT类：办公家具 运输设备 文体宣传）';
