# 高校选课系统（WEB 应用开发 · 实验一）

个人独立开发的高校选课系统，采用 **View / Controller / Service / DAO 四层架构**，
技术栈为原生 HTML + CSS + JavaScript + Jakarta Servlet 6.0 + 自编 JDBC DAO + MySQL。

功能只有两个：**学生登录** 与 **浏览可选课程**。

## 运行截图

登录页：

![登录页面](docs/screenshots/login.png)

课程页（使用 20260001 登录后）：

![课程页面](docs/screenshots/courses.png)

---

## 1. 运行环境

| 项目 | 版本 |
| --- | --- |
| JDK | OpenJDK 17.0.2（`maven.compiler.release=17`） |
| 构建工具 | Apache Maven 3.9.11 |
| Web 容器 | Apache Tomcat 10.1.62 |
| Web 规范 | Jakarta Servlet 6.0（`jakarta.servlet.*`） |
| 数据库 | MySQL 8.4.9（独立进程） |
| 前端 | 原生 HTML / CSS / JavaScript，Fetch API |

应用名 `course-system.war`，部署上下文 `/course-system`。

---

## 2. 目录结构

```
course-system/
├── pom.xml
├── README.md
├── db/
│   ├── init.sql          # 建库、建表、导入统一实验数据、创建实验账号
│   └── README.md         # 数据库专项说明
├── src/main/java/edu/course/
│   ├── controller/
│   │   ├── LoginServlet.java
│   │   ├── CourseServlet.java
│   │   └── JsonResponse.java
│   ├── service/
│   │   └── CourseService.java
│   ├── dao/
│   │   └── CourseDao.java
│   └── model/
│       ├── Student.java
│       ├── StudentAccount.java
│       └── Course.java
└── src/main/webapp/
    ├── index.html
    ├── courses.html
    ├── css/style.css
    └── js/
        ├── login.js
        └── courses.js
```

---

## 3. 数据库准备

### 3.1 产品与版本

MySQL 8.4.9，字符集 `utf8mb4`，库名 `course_system`。

表结构由学生自定，本实现使用两张表：

| 表 | 说明 |
| --- | --- |
| `student_account` | `student_id`(PK) / `student_name` / `password` |
| `course` | `course_id`(PK) / `course_name` / `teacher_name` / `credits` / `capacity` / `remaining` |

`student_id` 与 `course_id` 使用 `utf8mb4_0900_bin` 排序规则（二进制、NO PAD），
保证 DAO 的学号匹配区分大小写且不忽略尾部空格。
`course` 上有 CHECK 约束：`remaining >= 0 AND remaining <= capacity`。

### 3.2 安装与启动

Windows 下可解压 MySQL 8.4 免安装包，用自定义 `my.ini`（`basedir` / `datadir` / `port=3306`）启动：

```bat
mysqld.exe --defaults-file=D:\Dev\mysql\my.ini
```

确认 3306 端口处于 LISTENING 状态，或执行 `mysqladmin -u root ping`。

### 3.3 初始化

先改密码占位符：把 `db/init.sql` 里的 `CHANGE_ME_LOCAL_PASSWORD` 换成你自己设定的
本地密码（脚本刻意不写真实密码），记下这个值，稍后填入 `COURSE_DB_PASSWORD`。

在项目根目录执行（二选一）：

```bat
mysql -u root -p < db/init.sql
```

```sql
mysql -u root -p
source db/init.sql
```

脚本会：

1. `CREATE DATABASE IF NOT EXISTS course_system`（utf8mb4）
2. 建两张表（`IF NOT EXISTS`）
3. 导入 2 个学生账号与 4 门课程
4. 创建实验专用账号 `course_app`，只授予 `course_system.*` 的 `SELECT` 权限

**重复执行**：脚本不含 `DROP`，用 `ON DUPLICATE KEY UPDATE` 覆盖实验数据，
不会影响同一实例中的其他数据库；重复执行会把两张实验表恢复为统一数据。
`CREATE USER IF NOT EXISTS` 不会覆盖已存在账号的密码，如需改密请单独执行 `ALTER USER`。

### 3.4 驱动依赖

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <version>8.4.0</version>
</dependency>
```

默认 `compile` scope，打包进 `WEB-INF/lib`。`protobuf-java` 为该驱动的必要传递依赖。
`jakarta.servlet-api:6.0.0` 为 `provided`，不打入 WAR。

### 3.5 连接配置（进程环境变量）

DAO 只从进程环境变量读取连接信息，不在代码中硬编码：

| 环境变量 | 说明 | 示例 |
| --- | --- | --- |
| `COURSE_DB_URL` | JDBC 连接地址 | `jdbc:mysql://localhost:3306/course_system?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai` |
| `COURSE_DB_USER` | 实验数据库账号 | `course_app` |
| `COURSE_DB_PASSWORD` | 实验数据库密码 | 占位：`<your-db-password>` |

**Windows 命令行启动 Tomcat：**

```bat
set "COURSE_DB_URL=jdbc:mysql://localhost:3306/course_system?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai"
set "COURSE_DB_USER=course_app"
set "COURSE_DB_PASSWORD=<your-db-password>"
%CATALINA_HOME%\bin\startup.bat
```

> **必须带外层引号**。`COURSE_DB_URL` 里有 `&`，cmd 会把未加引号的 `&` 当成命令分隔符，
> 变量只被截断到 `...?useUnicode=true`，并报 `'characterEncoding' 不是内部或外部命令`。
> 验证方式：`echo %COURSE_DB_URL%` 应完整输出含两个 `&` 的整串。

**IntelliJ IDEA 启动 Tomcat：** Run/Debug Configurations → Tomcat Server → Startup/Connection →
Environment Variables 中填入上述三个变量。修改后必须重启 Tomcat 进程。

注意：在某个终端 `set` 的变量只对该终端及其子进程有效，从 IDE 或服务方式启动 Tomcat 时读不到。

### 3.6 连接测试

```bat
mysql -u course_app -p -e "USE course_system; SELECT COUNT(*) FROM course;"
```

预期返回 `4`。

---

## 4. 构建与部署

```bat
mvn clean package
```

产物：`target/course-system.war`。

部署步骤（避免运行旧版本）：

1. 停止 Tomcat
2. 删除 `%CATALINA_HOME%\webapps\course-system` 目录与旧 `course-system.war`
3. 复制新 WAR 到 `%CATALINA_HOME%\webapps\`
4. 设置第 3.5 节的环境变量后启动 Tomcat

访问：`http://localhost:8080/course-system/index.html`

确认页面与接口均来自同一应用（同一端口、同一上下文），数据库服务独立于 Tomcat 运行。

---

## 5. 测试账号

| 学号 | 密码 | 姓名 |
| --- | --- | --- |
| 20260001 | demo123 | 张三 |
| 20260002 | demo456 | 李四 |

统一课程数据（4 门，其中 CS003 满员）：

| courseId | courseName | teacherName | credits | capacity | remaining |
| --- | --- | --- | --- | --- | --- |
| CS001 | Web应用开发 | 王老师 | 3 | 40 | 15 |
| CS002 | 计算机网络 | 李老师 | 4 | 50 | 8 |
| CS003 | 数据库原理 | 张老师 | 3 | 40 | 0 |
| CS004 | 操作系统 | 刘老师 | 4 | 60 | 20 |

---

## 6. API 简介

响应统一为 `{"code":"...","message":"...","data":...}`，
`Content-Type: application/json; charset=UTF-8`，`Cache-Control: no-store`。

### POST /course-system/api/login

`application/x-www-form-urlencoded; charset=UTF-8`，参数 `studentId`、`password`，各出现一次。

| 场景 | HTTP | code |
| --- | --- | --- |
| 登录成功 | 200 | `SUCCESS`，data 为 `{studentId, studentName}` |
| 学号不存在 / 密码错误 | 401 | `INVALID_CREDENTIALS` |
| 缺参 / 空白 / 重复参数 / 内容类型错误 / 带查询串 | 400 | `INVALID_PARAMETER` |

会话：登录成功先使旧会话失效，再新建会话，属性 `studentId`（String），超时 1800 秒。

### GET /course-system/api/courses

| 场景 | HTTP | code |
| --- | --- | --- |
| 已登录 | 200 | `SUCCESS`，data 为 3 门课程数组（CS001、CS002、CS004） |
| 未登录 / 会话失效 | 401 | `UNAUTHORIZED` |
| 已登录但无可选课程 | 200 | `SUCCESS`，data 为 `[]` |

### 意外异常

内部异常与数据库失败统一返回 500 `INTERNAL_ERROR`，不伪装成登录失败或空课程列表。

---

## 7. 四层职责

| 层 | 职责 | 本实现中的类 |
| --- | --- | --- |
| View | 表单、交互、调用 API、渲染与错误提示 | `index.html`、`courses.html`、`css/`、`js/` |
| Controller | Servlet 映射、参数解析、Session 管理、状态码与 JSON 响应 | `LoginServlet`、`CourseServlet`、`JsonResponse` |
| Service | 验证学生身份、筛选可选课程 | `CourseService` |
| DAO | 数据库连接、查询、结果映射、资源释放 | `CourseDao` |

依赖方向为 Controller → Service → DAO，各层只依赖下一层的公开方法。
Controller 只做依赖组装（`new CourseService(new CourseDao())`），处理请求时只调用 Service。
Service 不引用 Servlet / HTTP / Session 对象。DAO 不实现登录验证或课程筛选规则。
数据库驱动相关代码仅出现在 `edu.course.dao` 包中。

---

## 8. 已完成测试

以下为在本机实际执行的结果（Tomcat 10.1.62 + MySQL 8.4.9）。

| 编号 | 测试操作 | 实际结果 |
| --- | --- | --- |
| T01 | 20260001 / demo123 登录 | 200 `SUCCESS`，返回张三 |
| T02 | 20260002 / demo456 登录 | 200 `SUCCESS`，返回李四 |
| T03 | 正确学号、错误密码 | 401 `INVALID_CREDENTIALS` |
| T04 | 不存在的学号 | 401 `INVALID_CREDENTIALS` |
| T05 | 缺密码 / 空白学号 / 重复参数 / 错误 Content-Type / 带查询串 | 均 400 `INVALID_PARAMETER` |
| T06 | 新会话直接 GET `/api/courses` | 401 `UNAUTHORIZED` |
| T07 | 登录后查询课程 | 200，data 为 3 条，字段与类型正确 |
| T08 | 检查 CS003 与顺序 | CS003 不存在；顺序 CS001、CS002、CS004 |
| T09 | 同一 Cookie 再次请求（刷新） | 200，无需重新登录 |
| T10 | 无 Cookie 访问 | 401，前端提示并引导登录 |
| T11 | 登录成功后再次错误登录，再查课程 | 后续课程请求 401 |
| T12 | 单独检查 DAO 与 Service | DAO 返回 4 门（含 CS003）；Service 返回 3 门；Student 不含密码字段 |
| T13 | 干净环境打包与部署 | `mvn clean package` 成功，WAR 部署后正常运行 |
| T14 | CS003 的 remaining 改为 1 再查 | 立即出现 CS003；恢复为 0 后消失 |
| T15 | 停止数据库后请求登录/课程 | 均 500 `INTERNAL_ERROR`；恢复后正常 |

附加验证：密码尾部空格、密码大小写变化均返回 401；`GET /api/login` 返回 405（Tomcat 默认处理）。

---

## 9. 已知问题与说明

1. 密码以明文存储与比较，仅为教学简化，不适用于生产系统。
2. 每次查询新建 JDBC 连接，未使用连接池（实验禁止使用连接池框架）；并发量很小，可满足要求。
   连接与查询各设 5 秒超时（`DriverManager.setLoginTimeout` + `PreparedStatement.setQueryTimeout`），
   数据库主机不可达时不会把 Tomcat 请求线程挂到 TCP 超时。
3. 未实现注册、注销、选课、退课、管理员、验证码、分页、搜索等功能，属于实验要求之外。
4. 会话超时无法在测试中真实等待 30 分钟，仅确认 `setMaxInactiveInterval(1800)` 已生效；
   会话失效通过清 Cookie 与重新部署模拟。
5. 前端未保存登录用户名，刷新后仅展示课程列表，不展示当前登录人（契约未要求）。
