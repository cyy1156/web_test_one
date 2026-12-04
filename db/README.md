# 数据库说明（db/）

## 产品与版本

- MySQL 8.4.9
- 库名：`course_system`
- 字符集：`utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`
- 表：`student_account`、`course`

## 初始化

```bat
mysql -u root -p < db/init.sql
```

或在 mysql 客户端内：

```sql
source db/init.sql
```

执行顺序：脚本为单文件，按文件顺序执行即可。

重复执行说明：

- 只使用 `CREATE DATABASE IF NOT EXISTS` / `CREATE TABLE IF NOT EXISTS` / `ON DUPLICATE KEY UPDATE`，
  不含 `DROP`，不会破坏同一实例中的其他数据库。
- 重复执行会把两张实验表的数据恢复为统一实验数据。
- `CREATE USER IF NOT EXISTS` 不会修改已存在账号的密码。

## 实验专用账号

脚本创建 `course_app`，仅授予 `course_system.*` 的 `SELECT` 权限，
不要求使用 root 或管理员账号运行 Web 应用。

**密码不写在脚本里。** 执行前先把 `db/init.sql` 中的
`CHANGE_ME_LOCAL_PASSWORD` 替换为你自己设定的本地密码，然后把同一个值写进
`COURSE_DB_PASSWORD` 环境变量。若账号已存在（重复执行），`CREATE USER IF NOT EXISTS`
不会改密，需要单独执行：

```sql
ALTER USER 'course_app'@'localhost' IDENTIFIED BY '你的新密码';
```

> 该账号只有 `SELECT` 权限，属于本机实验用途；真实部署请使用独立强口令并妥善保管，
> 不要提交到版本库。

## 驱动 Maven 坐标

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <version>8.4.0</version>
</dependency>
```

## 环境变量

| 变量 | 说明 |
| --- | --- |
| `COURSE_DB_URL` | 如 `jdbc:mysql://localhost:3306/course_system?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai` |
| `COURSE_DB_USER` | 如 `course_app` |
| `COURSE_DB_PASSWORD` | 占位：`<your-db-password>`，请勿提交真实密码 |

## 连接测试

```bat
mysql -u course_app -p -e "USE course_system; SELECT COUNT(*) FROM course;"
```

预期结果：`4`。

```bat
mysql -u course_app -p -e "USE course_system; SELECT * FROM course ORDER BY course_id;"
```

预期看到 CS001、CS002、CS003、CS004 四行，其中 CS003 的 remaining 为 0。
