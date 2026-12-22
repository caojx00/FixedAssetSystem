-- ----------------------------
-- 固定资产管理：增量菜单（在已执行过 fas_asset.sql 的现有库上执行）
-- 内容：新增"资产统计"菜单 fixmanage:assetStat:list 及"统计导出"按钮权限 fixmanage:assetStat:export
-- 说明：使用 where not exists 保证可重复执行
-- 执行后非 admin 角色需在角色管理中勾选对应菜单并重新登录
-- ----------------------------
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
select 2008, '资产统计', 2000, 2, 'assetStat', 'fixmanage/asset/stat/index', '', '', 1, 0, 'C', '0', '0', 'fixmanage:assetStat:list', 'chart', 'admin', sysdate(), '', null, '固定资产统计报表'
from dual
where not exists (select 1 from sys_menu where perms = 'fixmanage:assetStat:list');

insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
select 2009, '统计导出', 2008, 1, '', '', '', '', 1, 0, 'F', '0', '0', 'fixmanage:assetStat:export', '#', 'admin', sysdate(), '', null, ''
from dual
where not exists (select 1 from sys_menu where perms = 'fixmanage:assetStat:export');
