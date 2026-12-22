-- ----------------------------
-- 固定资产管理：增量脚本-资产图片表（在已执行过 fas_asset.sql 的现有库上执行）
-- 内容：新增 fas_asset_image（资产与图片的关联表，支持多图、排序、按资产级联删除）
-- 说明：使用 create table if not exists 保证可重复执行；不新增菜单与权限，图片接口复用固定资产已有权限点
--       已有库执行顺序：ry_20260417.sql（若依基础表）-> fas_asset.sql -> fas_asset_type_incr.sql -> 本脚本
-- ----------------------------

create table if not exists fas_asset_image (
  image_id          bigint(20)      not null auto_increment    comment '图片ID',
  asset_id          bigint(20)      not null                   comment '资产ID（fas_asset_info.asset_id）',
  image_url         varchar(500)    not null                   comment '图片地址（相对路径，以 /profile 开头，可通过 http(s)://服务地址/profile/... 直接访问）',
  image_name        varchar(255)    default null               comment '图片原始名称',
  sort_no           int(4)          default 0                  comment '排序序号（升序展示）',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  update_by         varchar(64)     default ''                 comment '更新者',
  update_time       datetime                                   comment '更新时间',
  remark            varchar(500)    default null               comment '备注',
  primary key (image_id),
  key idx_fas_asset_image_asset (asset_id)
) engine=innodb auto_increment=1 comment = '固定资产图片表';

-- 若历史库中已存在同名表但缺少索引，可择机执行下面语句补齐（重复执行会报索引已存在，属正常提示）
-- alter table fas_asset_image add index idx_fas_asset_image_asset (asset_id);
