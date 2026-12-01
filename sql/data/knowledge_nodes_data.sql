USE zhuoxue;

INSERT IGNORE INTO knowledge_nodes (user_id, parent_id, stage, subject, name, level)
VALUES (0, 0, '大学', 'Python', 'Python', 1);
SET @subject_id = (SELECT id FROM knowledge_nodes
                   WHERE user_id = 0 AND stage = '大学' AND level = 1 AND name = 'Python');

INSERT IGNORE INTO knowledge_nodes (user_id, parent_id, stage, subject, name, level)
SELECT 0, @subject_id, '大学', 'Python', t.name, 2
FROM (
    SELECT 'Python 基础语法' AS name UNION ALL SELECT '流程控制' UNION ALL
    SELECT '内置数据结构' UNION ALL SELECT '函数与模块' UNION ALL
    SELECT '面向对象编程' UNION ALL SELECT '文件与数据处理' UNION ALL
    SELECT '常用标准库与进阶特性' UNION ALL SELECT '数据分析入门'
) t;

INSERT IGNORE INTO knowledge_nodes (user_id, parent_id, stage, subject, name, level)
SELECT 0, c.id, '大学', 'Python', p.leaf, 3
FROM (
    SELECT 'Python 基础语法' AS chapter, '变量与数据类型' AS leaf UNION ALL
    SELECT 'Python 基础语法', '输入输出与格式化' UNION ALL
    SELECT 'Python 基础语法', '运算符与表达式' UNION ALL
    SELECT 'Python 基础语法', '注释与代码规范' UNION ALL
    SELECT '流程控制', '条件分支 if-elif-else' UNION ALL
    SELECT '流程控制', 'for 循环与 range' UNION ALL
    SELECT '流程控制', 'while 循环与循环控制' UNION ALL
    SELECT '流程控制', '循环嵌套' UNION ALL
    SELECT '内置数据结构', '列表与切片' UNION ALL
    SELECT '内置数据结构', '元组与不可变序列' UNION ALL
    SELECT '内置数据结构', '字典的键值操作' UNION ALL
    SELECT '内置数据结构', '集合与去重运算' UNION ALL
    SELECT '内置数据结构', '字符串常用方法' UNION ALL
    SELECT '函数与模块', '函数定义与参数传递' UNION ALL
    SELECT '函数与模块', '可变参数与关键字参数' UNION ALL
    SELECT '函数与模块', '作用域与闭包' UNION ALL
    SELECT '函数与模块', '模块导入与包结构' UNION ALL
    SELECT '函数与模块', '匿名函数与高阶函数' UNION ALL
    SELECT '面向对象编程', '类与实例化' UNION ALL
    SELECT '面向对象编程', '属性与方法' UNION ALL
    SELECT '面向对象编程', '继承与多态' UNION ALL
    SELECT '面向对象编程', '特殊方法与运算符重载' UNION ALL
    SELECT '面向对象编程', '异常处理机制' UNION ALL
    SELECT '文件与数据处理', '文件读写与上下文管理' UNION ALL
    SELECT '文件与数据处理', 'CSV 与 JSON 处理' UNION ALL
    SELECT '文件与数据处理', '路径与目录操作' UNION ALL
    SELECT '文件与数据处理', '文本编码处理' UNION ALL
    SELECT '常用标准库与进阶特性', '迭代器与生成器' UNION ALL
    SELECT '常用标准库与进阶特性', '装饰器' UNION ALL
    SELECT '常用标准库与进阶特性', '列表推导式与生成器表达式' UNION ALL
    SELECT '常用标准库与进阶特性', '日期时间处理' UNION ALL
    SELECT '常用标准库与进阶特性', '正则表达式' UNION ALL
    SELECT '数据分析入门', 'NumPy 数组基础' UNION ALL
    SELECT '数据分析入门', 'Pandas DataFrame 操作' UNION ALL
    SELECT '数据分析入门', '数据清洗与缺失值处理' UNION ALL
    SELECT '数据分析入门', 'Matplotlib 基础绘图'
) p
JOIN knowledge_nodes c
  ON c.user_id = 0 AND c.stage = '大学' AND c.level = 2 AND c.name = p.chapter;