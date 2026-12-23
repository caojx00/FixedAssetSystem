-- ----------------------------
-- 错题本组卷：题目图片排版空白（可重复执行，老库补列）
--   1. wb_paper.question_gap：试卷全局每题作答空白高度（毫米）；
--   2. wb_paper_question.gap：单题作答空白高度（毫米），null表示沿用全局值。
-- ----------------------------

set @sql = (
  select if(count(*) = 0,
    'alter table wb_paper add column question_gap int not null default 10 comment ''每题作答空白高度（毫米）'' after include_answer',
    'select 1')
  from information_schema.columns
  where table_schema = database() and table_name = 'wb_paper' and column_name = 'question_gap'
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;

set @sql = (
  select if(count(*) = 0,
    'alter table wb_paper_question add column gap int default null comment ''本题作答空白高度（毫米），null沿用试卷全局值'' after score',
    'select 1')
  from information_schema.columns
  where table_schema = database() and table_name = 'wb_paper_question' and column_name = 'gap'
);
prepare stmt from @sql;
execute stmt;
deallocate prepare stmt;
