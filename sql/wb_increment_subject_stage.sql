-- ----------------------------
-- 错题本：按学段区分科目 + 题干允许为空（可重复执行）
-- 说明：
--   1. 保留原九科字典 wb_subject 不动，仅新增小学/初中/高中三个科目字典；
--   2. wb_question.content 改为允许为空，服务端空值统一存空字符串；
--   3. 本脚本可重复执行。
-- ----------------------------

alter table wb_question modify column content longtext null comment '题干文本';

delete from sys_dict_data where dict_type in
  ('wb_subject_primary', 'wb_subject_junior', 'wb_subject_senior');
delete from sys_dict_type where dict_type in
  ('wb_subject_primary', 'wb_subject_junior', 'wb_subject_senior');

insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('小学科目', 'wb_subject_primary', '0', 'admin', sysdate(), '小学阶段科目：语文、数学、英语');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('初中科目', 'wb_subject_junior', '0', 'admin', sysdate(), '初中阶段科目：语文、数学、英语、物理、化学、政治');
insert into sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
values ('高中科目', 'wb_subject_senior', '0', 'admin', sysdate(), '高中阶段科目：九大学科');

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
