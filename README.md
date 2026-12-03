 @PostMapping("/sendMsg")
    public R<String> sendMsg(@RequestBody User user, HttpSession session) {
        String phone = user.getPhone();
        if (!StringUtils.hasText(phone)) {
            return R.error("手机号不能为空");
        }

        // 生成 6 位随机验证码
        String code = ValidateCodeUtils.generateCode(6);

        // 实际开发中调用短信服务发送，这里打印到控制台代替
        log.info("手机号 {} 的验证码为：{}", phone, code);

        // 将验证码保存到 Session，登录时比对
        session.setAttribute(phone, code);

        // 注意：响应中不携带验证码
        return R.success("验证码发送成功");
    }

public class EmployeeController {

    /** 同一账号 5 分钟内最多允许失败 5 次 */
    private static final int MAX_FAIL_COUNT = 5;
    /** 统计窗口和锁定时长：5 分钟 */
    private static final long LOCK_MILLIS = 5 * 60 * 1000L;
    /** 记录每个账号的登录失败情况 */
    private static final ConcurrentHashMap<String, FailRecord> FAIL_RECORDS = new ConcurrentHashMap<>();

    @Autowired
    private EmployeeService employeeService;

    /**
     * 员工登录（含登录失败次数限制）
     */
    @PostMapping("/login")
    public R<Employee> login(HttpServletRequest request, @RequestBody Employee employee) {
        String username = employee.getUsername();

        if (!StringUtils.hasText(username) || !StringUtils.hasText(employee.getPassword())) {
            return R.error("用户名或密码不能为空");
        }
        
