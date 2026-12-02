---
alwaysApply: true
---
1、遵循阿里巴巴java开发规范，命名见命知义，禁止拼音缩写；
2、后端分层清晰：controller只做参数校验，业务逻辑写service，SQL走MyBatis；
3、Vue同意使用组合式API（script setup）,组件名大驼峰，样式加scoped；
4、类与组件头部写注释说明用途，生成代码后附一句修改说明；
5、需求不明确时先向用户提问确认，不要擅自假设字段与接口