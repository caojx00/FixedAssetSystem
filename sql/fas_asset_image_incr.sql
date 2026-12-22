-- ----------------------------
-- 固定资产管理：增量脚本-资产图片表（在已执行过 fas_asset.sql 的现有库上执行）
-- 内容：新增 fas_asset_image（资产与图片的关联表，支持多图、排序、按资产级联删除），
--       并对 (asset_id, sort_no) 加唯一约束，约束并发追加时排序号不重复
-- 说明：使用 create table if not exists / 临时表重编号 / 条件建索引，保证脚本可重复执行；
--       不新增菜单与权限，图片接口复用固定资产已有权限点
--       已有库执行顺序：ry_20260417.sql（若依基础表）-> fas_asset.sql -> fas_asset_type_incr.sql -> 本脚本
-- ----------------------------

create table if not exists fas_asset_image (
  image_id          bigint(20)      not null auto_increment    comment '图片ID',
  asset_id          bigint(20)      not null                   comment '资产ID（fas_asset_info.asset_id）',
  image_url         varchar(500)    not null                   comment '图片地址（相对路径，以 /profile 开头，可通过 http(s)://服务地址/profile/... 直接访问）',
  image_name        varchar(255)    default null               comment '图片原始名称',
  sort_no           int(4)          default 0                  comment '排序序号（升序展示，同一资产内唯一）',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  update_by         varchar(64)     default ''                 comment '更新者',
  update_time       datetime                                   comment '更新时间',
  remark            varchar(500)    default null               comment '备注',
  primary key (image_id),
  key idx_fas_asset_image_asset (asset_id),
  unique key uk_fas_asset_image_asset_sort (asset_id, sort_no)
) engine=innodb auto_increment=1 comment = '固定资产图片表';

-- 历史库补约束前置动作：把同一资产下的排序号重排为 1..n
-- 排序依据沿用展示顺序（sort_no 升序、image_id 升序），因此重复序号与空洞会被一并消除，
-- 重排后结果稳定，脚本重复执行不会改变数据
drop temporary table if exists tmp_fas_asset_image_sort;
create temporary table tmp_fas_asset_image_sort (
  image_id bigint(20) not null,
  sort_no  int(4)     not null,
  primary key (image_id)
) engine=innodb;

insert into tmp_fas_asset_image_sort (image_id, sort_no)
select image_id, row_number() over (partition by asset_id order by sort_no asc, image_id asc)
from fas_asset_image;

update fas_asset_image i
  join tmp_fas_asset_image_sort t on t.image_id = i.image_id
set i.sort_no = t.sort_no
where i.sort_no <> t.sort_no;

drop temporary table if exists tmp_fas_asset_image_sort;

-- 历史库补约束：仅在唯一索引缺失时创建（已存在则跳过提示，不报错）
set @uk_exists = (select count(*)
                  from information_schema.statistics
                  where table_schema = database()
                    and table_name = 'fas_asset_image'
                    and index_name = 'uk_fas_asset_image_asset_sort');

set @ddl = if(@uk_exists = 0,
  'alter table fas_asset_image add unique key uk_fas_asset_image_asset_sort (asset_id, sort_no)',
  'select ''uk_fas_asset_image_asset_sort 已存在，跳过'' as message');

prepare stmt from @ddl;
execute stmt;
deallocate prepare stmt;
