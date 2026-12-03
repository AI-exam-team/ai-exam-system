# 登录与 JWT 本地运行说明（T2）

当前 T2 阶段用户存储为内存实现，账号由配置在启动时初始化，密码以 BCrypt 散列保存。生产持久化（`docs/database/users.sql`）在后续任务接入。

## 启动

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

`dev` profile 从环境变量读取配置，仓库中不含任何密钥或口令：

| 环境变量 | 用途 |
| --- | --- |
| `AUTH_JWT_SECRET` | JWT 签名密钥，至少 32 字节 |
| `AUTH_JWT_EXPIRY_SECONDS` | 有效期秒数，默认 7200 |
| `APP_BOOTSTRAP_TEACHER_USERNAME` / `APP_BOOTSTRAP_TEACHER_PASSWORD` | 初始化教师账号 |
| `APP_BOOTSTRAP_STUDENT_USERNAME` / `APP_BOOTSTRAP_STUDENT_PASSWORD` | 初始化学生账号 |

未设置账号变量时不会创建任何用户；未设置 `AUTH_JWT_SECRET` 时应用启动失败（`JwtService` 的 fail-fast 校验）。

## 测试

```bash
mvn -B verify
```

`AuthIT` 在运行时随机生成 JWT 密钥与测试口令（`@DynamicPropertySource`），不提交任何 secret 到仓库。
