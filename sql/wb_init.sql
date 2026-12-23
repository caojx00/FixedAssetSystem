-- ----------------------------
-- 错题本与组卷模块（fas-wrongbook）
-- 说明：
--   1. 本脚本可重复执行：表使用 create table if not exists，字典与菜单先清理再写入；
--   2. 科目固定九科：语文、数学、英语、物理、化学、生物、历史、政治、地理；
--   3. 年级覆盖小学1-6、初中1-3、高中1-3；
--   4. 图片与试卷文件沿用若依 /profile 映射，本脚本不涉及文件表。
-- ----------------------------

-- ----------------------------
-- 1、拍照与切题记录
-- ----------------------------
create table if not exists wb_photo (
  photo_id      bigint          not null auto_increment    comment '拍照记录ID',
  image_path    varchar(255)    not null                   comment '原图访问路径（/profile/...）',
  image_name    varchar(255)    default ''                 comment '原图文件名',
  grade         varchar(32)     default ''                 comment '年级',
  subject       varchar(32)     default ''                 comment '科目',
  block_count   int             default 0                  comment '切题数量',
  ocr_result    longtext                                   comment '百度OCR原始返回',
  status        char(1)         default '0'                comment '状态（0成功 1失败）',
  dept_id       bigint          default null               comment '部门ID',
  create_by     varchar(64)     default ''                 comment '创建者',
  create_time   datetime                                   comment '创建时间',
  update_by     varchar(64)     default ''                 comment '更新者',
  update_time   datetime                                   comment '更新时间',
  remark        varchar(500)    default null               comment '备注',
  primary key (photo_id),
  key idx_wb_photo_grade_subject (grade, subject),
  key idx_wb_photo_create_by (create_by)
) engine=innodb default charset=utf8mb4 comment='拍照与切题记录表';

-- ----------------------------
-- 2、错题
-- ----------------------------
create table if not exists wb_question (
  question_id     bigint          not null auto_increment  comment '错题ID',
  photo_id        bigint          default null             comment '来源拍照记录ID',
  grade           varchar(32)     not null                 comment '年级',
  subject         varchar(32)     not null                 comment '科目',
  question_type   varchar(32)     default null             comment '题型（单选题 多选题 填空题 判断题 解答题 作文题 其他）',
  difficulty      varchar(32)     default null             comment '难度（简单 中等 困难）',
  content         longtext                                 comment '题干文本',
  answer          longtext                                 comment '答案',
  analysis        longtext                                 comment '解析',
  original_image  varchar(255)    default null             comment '带笔迹原图路径',
  clean_image     varchar(255)    default null             comment '去手写图路径',
  status          char(1)         default '0'              comment '状态（0未掌握 1复习中 2已掌握）',
  dept_id         bigint          default null             comment '部门ID',
  create_by       varchar(64)     default ''               comment '创建者',
  create_time     datetime                                 comment '创建时间',
  update_by       varchar(64)     default ''               comment '更新者',
  update_time     datetime                                 comment '更新时间',
  remark          varchar(500)    default null             comment '备注',
  primary key (question_id),
  key idx_wb_question_grade_subject (grade, subject),
  key idx_wb_question_photo (photo_id),
  key idx_wb_question_create_by (create_by)
) engine=innodb default charset=utf8mb4 comment='错题表';

-- ----------------------------
-- 3、试卷
-- ----------------------------
create table if not exists wb_paper (
  paper_id        bigint          not null auto_increment  comment '试卷ID',
  title           varchar(128)    not null                 comment '试卷标题',
  grade           varchar(32)     not null                 comment '年级',
  subject         varchar(32)     not null                 comment '科目',
  include_answer  char(1)         default '0'              comment '是否附答案（1是 0否）',
  question_gap    int             not null default 10      comment '每题作答空白高度（毫米）',
  question_count  int             default 0                comment '题目数量',
  total_score     decimal(8,2)    default 0.00             comment '试卷总分',
  pdf_path        varchar(255)    default null             comment 'PDF访问路径',
  word_path       varchar(255)    default null             comment 'Word访问路径',
  dept_id         bigint          default null             comment '部门ID',
  create_by       varchar(64)     default ''               comment '创建者',
  create_time     datetime                                 comment '创建时间',
  update_by       varchar(64)     default ''               comment '更新者',
  update_time     datetime                                 comment '更新时间',
  remark          varchar(500)    default null             comment '备注',
  primary key (paper_id),
  key idx_wb_paper_grade_subject (grade, subject),
  key idx_wb_paper_create_by (create_by)
) engine=innodb default charset=utf8mb4 comment='试卷表';

-- ----------------------------
-- 4、试卷与错题关联（含顺序、分值）
-- ----------------------------
create table if not exists wb_paper_question (
  id           bigint        not null auto_increment      comment '关联ID',
  paper_id     bigint        not null                     comment '试卷ID',
  question_id  bigint        not null                     comment '错题ID',
  sort_no      int           default 0                    comment '题目顺序（从1开始）',
  score        decimal(6,2)  default 0.00                 comment '题目分值',
  gap          int           default null                 comment '本题作答空白高度（毫米），null沿用试卷全局值',
  primary key (id),
  unique key uk_wb_paper_question (paper_id, question_id),
  key idx_wb_paper_question_question (question_id)
) engine=innodb default charset=utf8mb4 comment='试卷与错题关联表';

-- ----------------------------
-- 5、字典数据（先清理后写入，保证可重复执行）
-- ----------------------------
delete from sys_dict_data where dict_type in
  ('wb_grade', 'wb_question_type', 'wb_question_difficulty', 'wb_question_status',
   'wb_subject_primary', 'wb_subject_junior', 'wb_subject_senior');
delete from sys_dict_type where dict_type in
  ('wb_grade', 'wb_question_type', 'wb_question_difficulty', 'wb_question_status',
   'wb_subject_primary', 'wb_subject_junior', 'wb_subject_senior');

insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('错题年级', 'wb_grade', '0', 'admin', sysdate(), '错题本年级：小学1-6、初中1-3、高中1-3');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
select '错题科目', 'wb_subject', '0', 'admin', sysdate(), '错题本九大学科'
from dual where not exists (select 1 from sys_dict_type where dict_type = 'wb_subject');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('小学科目', 'wb_subject_primary', '0', 'admin', sysdate(), '小学阶段科目：语文、数学、英语');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('初中科目', 'wb_subject_junior', '0', 'admin', sysdate(), '初中阶段科目：语文、数学、英语、物理、化学、政治');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('高中科目', 'wb_subject_senior', '0', 'admin', sysdate(), '高中阶段科目：九大学科');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('错题题型', 'wb_question_type', '0', 'admin', sysdate(), '错题题型');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('错题难度', 'wb_question_difficulty', '0', 'admin', sysdate(), '错题难度');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('错题状态', 'wb_question_status', '0', 'admin', sysdate(), '错题掌握状态');

-- 年级：小学1-6
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '小学一年级', '小学一年级', 'wb_grade', '', 'primary', 'Y', '0', 'admin', sysdate(), '小学1年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '小学二年级', '小学二年级', 'wb_grade', '', 'primary', 'N', '0', 'admin', sysdate(), '小学2年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '小学三年级', '小学三年级', 'wb_grade', '', 'primary', 'N', '0', 'admin', sysdate(), '小学3年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '小学四年级', '小学四年级', 'wb_grade', '', 'primary', 'N', '0', 'admin', sysdate(), '小学4年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '小学五年级', '小学五年级', 'wb_grade', '', 'primary', 'N', '0', 'admin', sysdate(), '小学5年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (6, '小学六年级', '小学六年级', 'wb_grade', '', 'primary', 'N', '0', 'admin', sysdate(), '小学6年级');
-- 年级：初中1-3
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (7, '初中一年级', '初中一年级', 'wb_grade', '', 'success', 'N', '0', 'admin', sysdate(), '初中1年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (8, '初中二年级', '初中二年级', 'wb_grade', '', 'success', 'N', '0', 'admin', sysdate(), '初中2年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (9, '初中三年级', '初中三年级', 'wb_grade', '', 'success', 'N', '0', 'admin', sysdate(), '初中3年级');
-- 年级：高中1-3
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (10, '高中一年级', '高中一年级', 'wb_grade', '', 'warning', 'N', '0', 'admin', sysdate(), '高中1年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (11, '高中二年级', '高中二年级', 'wb_grade', '', 'warning', 'N', '0', 'admin', sysdate(), '高中2年级');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (12, '高中三年级', '高中三年级', 'wb_grade', '', 'warning', 'N', '0', 'admin', sysdate(), '高中3年级');

-- 科目：九科（已存在则保留，避免影响历史数据）
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 1, '语文', '语文', 'wb_subject', '', 'primary', 'Y', '0', 'admin', sysdate(), '科目-语文'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '语文');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 2, '数学', '数学', 'wb_subject', '', 'primary', 'N', '0', 'admin', sysdate(), '科目-数学'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '数学');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 3, '英语', '英语', 'wb_subject', '', 'primary', 'N', '0', 'admin', sysdate(), '科目-英语'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '英语');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 4, '物理', '物理', 'wb_subject', '', 'success', 'N', '0', 'admin', sysdate(), '科目-物理'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '物理');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 5, '化学', '化学', 'wb_subject', '', 'success', 'N', '0', 'admin', sysdate(), '科目-化学'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '化学');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 6, '生物', '生物', 'wb_subject', '', 'success', 'N', '0', 'admin', sysdate(), '科目-生物'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '生物');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 7, '历史', '历史', 'wb_subject', '', 'warning', 'N', '0', 'admin', sysdate(), '科目-历史'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '历史');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 8, '政治', '政治', 'wb_subject', '', 'warning', 'N', '0', 'admin', sysdate(), '科目-政治'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '政治');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
select 9, '地理', '地理', 'wb_subject', '', 'warning', 'N', '0', 'admin', sysdate(), '科目-地理'
from dual where not exists (select 1 from sys_dict_data where dict_type = 'wb_subject' and dict_value = '地理');

-- 小学阶段科目：语文、数学、英语
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '语文', '语文', 'wb_subject_primary', '', 'primary', 'Y', '0', 'admin', sysdate(), '小学科目-语文');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '数学', '数学', 'wb_subject_primary', '', 'primary', 'N', '0', 'admin', sysdate(), '小学科目-数学');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '英语', '英语', 'wb_subject_primary', '', 'primary', 'N', '0', 'admin', sysdate(), '小学科目-英语');

-- 初中阶段科目：语文、数学、英语、物理、化学、政治
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '语文', '语文', 'wb_subject_junior', '', 'primary', 'Y', '0', 'admin', sysdate(), '初中科目-语文');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '数学', '数学', 'wb_subject_junior', '', 'primary', 'N', '0', 'admin', sysdate(), '初中科目-数学');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '英语', '英语', 'wb_subject_junior', '', 'primary', 'N', '0', 'admin', sysdate(), '初中科目-英语');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '物理', '物理', 'wb_subject_junior', '', 'success', 'N', '0', 'admin', sysdate(), '初中科目-物理');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '化学', '化学', 'wb_subject_junior', '', 'success', 'N', '0', 'admin', sysdate(), '初中科目-化学');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (6, '政治', '政治', 'wb_subject_junior', '', 'warning', 'N', '0', 'admin', sysdate(), '初中科目-政治');

-- 高中阶段科目：九大学科
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '语文', '语文', 'wb_subject_senior', '', 'primary', 'Y', '0', 'admin', sysdate(), '高中科目-语文');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '数学', '数学', 'wb_subject_senior', '', 'primary', 'N', '0', 'admin', sysdate(), '高中科目-数学');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '英语', '英语', 'wb_subject_senior', '', 'primary', 'N', '0', 'admin', sysdate(), '高中科目-英语');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '物理', '物理', 'wb_subject_senior', '', 'success', 'N', '0', 'admin', sysdate(), '高中科目-物理');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '化学', '化学', 'wb_subject_senior', '', 'success', 'N', '0', 'admin', sysdate(), '高中科目-化学');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (6, '生物', '生物', 'wb_subject_senior', '', 'success', 'N', '0', 'admin', sysdate(), '高中科目-生物');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (7, '历史', '历史', 'wb_subject_senior', '', 'warning', 'N', '0', 'admin', sysdate(), '高中科目-历史');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (8, '政治', '政治', 'wb_subject_senior', '', 'warning', 'N', '0', 'admin', sysdate(), '高中科目-政治');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (9, '地理', '地理', 'wb_subject_senior', '', 'warning', 'N', '0', 'admin', sysdate(), '高中科目-地理');

-- 题型
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '单选题', '单选题', 'wb_question_type', '', 'primary', 'Y', '0', 'admin', sysdate(), '题型-单选题');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '多选题', '多选题', 'wb_question_type', '', 'primary', 'N', '0', 'admin', sysdate(), '题型-多选题');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '填空题', '填空题', 'wb_question_type', '', 'info', 'N', '0', 'admin', sysdate(), '题型-填空题');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (4, '判断题', '判断题', 'wb_question_type', '', 'info', 'N', '0', 'admin', sysdate(), '题型-判断题');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (5, '解答题', '解答题', 'wb_question_type', '', 'success', 'N', '0', 'admin', sysdate(), '题型-解答题');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (6, '作文题', '作文题', 'wb_question_type', '', 'warning', 'N', '0', 'admin', sysdate(), '题型-作文题');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (7, '其他', '其他', 'wb_question_type', '', 'info', 'N', '0', 'admin', sysdate(), '题型-其他');

-- 难度
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '简单', '简单', 'wb_question_difficulty', '', 'success', 'Y', '0', 'admin', sysdate(), '难度-简单');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '中等', '中等', 'wb_question_difficulty', '', 'warning', 'N', '0', 'admin', sysdate(), '难度-中等');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '困难', '困难', 'wb_question_difficulty', '', 'danger', 'N', '0', 'admin', sysdate(), '难度-困难');

-- 掌握状态
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (1, '未掌握', '0', 'wb_question_status', '', 'danger', 'Y', '0', 'admin', sysdate(), '错题状态-未掌握');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (2, '复习中', '1', 'wb_question_status', '', 'warning', 'N', '0', 'admin', sysdate(), '错题状态-复习中');
insert into sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
values (3, '已掌握', '2', 'wb_question_status', '', 'success', 'N', '0', 'admin', sysdate(), '错题状态-已掌握');

-- ----------------------------
-- 6、菜单与权限（菜单ID区间 2100-2199，重复执行会先清理该区间）
-- ----------------------------
delete from sys_role_menu where menu_id between 2100 and 2199;
delete from sys_menu where menu_id between 2100 and 2199;

insert into sys_menu values (2100, '错题管理', 0,    6, 'wrongbook',  null,                          '', '', 1, 0, 'M', '1', '0', '',                        'documentation', 'admin', sysdate(), '', null, '错题本与组卷目录（前端页面未开发，暂隐藏）');
insert into sys_menu values (2101, '错题本',   2100, 1, 'question',   'wrongbook/question/index',    '', '', 1, 0, 'C', '1', '0', 'wb:question:list',        'form',          'admin', sysdate(), '', null, '错题管理菜单（前端页面未开发，暂隐藏）');
insert into sys_menu values (2102, '错题查询', 2101, 1, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:question:query',       '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2103, '错题新增', 2101, 2, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:question:add',         '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2104, '错题修改', 2101, 3, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:question:edit',        '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2105, '错题删除', 2101, 4, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:question:remove',      '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2106, '拍照切题', 2100, 2, 'photo',      'wrongbook/photo/index',       '', '', 1, 0, 'C', '1', '0', 'wb:photo:list',           'camera',        'admin', sysdate(), '', null, '拍照与切题记录菜单（前端页面未开发，暂隐藏）');
insert into sys_menu values (2107, '记录查询', 2106, 1, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:photo:query',          '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2108, '图片切题', 2106, 2, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:photo:split',          '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2109, '试卷去手写', 2106, 3, '',         '',                            '', '', 1, 0, 'F', '0', '0', 'wb:photo:deHandwriting',  '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2110, '记录删除', 2106, 4, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:photo:remove',         '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2111, '试卷管理', 2100, 3, 'paper',      'wrongbook/paper/index',       '', '', 1, 0, 'C', '1', '0', 'wb:paper:list',           'documentation', 'admin', sysdate(), '', null, '错题组卷与试卷管理菜单（前端页面未开发，暂隐藏）');
insert into sys_menu values (2112, '试卷查询', 2111, 1, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:paper:query',          '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2113, '组卷',     2111, 2, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:paper:add',            '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2114, '试卷下载', 2111, 3, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:paper:download',       '#',             'admin', sysdate(), '', null, '');
insert into sys_menu values (2115, '试卷删除', 2111, 4, '',           '',                            '', '', 1, 0, 'F', '0', '0', 'wb:paper:remove',         '#',             'admin', sysdate(), '', null, '');
