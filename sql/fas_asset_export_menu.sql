-- ----------------------------
-- 固定资产管理：增量菜单（在已执行过 fas_asset.sql 的现有库上执行）
-- 内容：新增"资产导出"按钮权限 fixmanage:asset:export
-- 说明：使用 where not exists 保证可重复执行
-- ----------------------------
insert into sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
select 2007, '资产导出', 2001, 6, '', '', '', '', 1, 0, 'F', '0', '0', 'fixmanage:asset:export', '#', 'admin', sysdate(), '', null, ''
from dual
where not exists (select 1 from sys_menu where perms = 'fixmanage:asset:export');
