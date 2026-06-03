package service;

import dao.TaskDAO;
import entity.Task;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

public class TaskService {
    private final TaskDAO dao;
    private final Scanner scanner;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public TaskService(TaskDAO dao, Scanner scanner) {
        this.dao = dao;
        this.scanner = scanner;
        dao.initTable();
    }

    public void showTodayTasks() {
        List<Task> tasks = dao.getTodayTasks();
        printHeader(" 今日DDL ");
        if (tasks.isEmpty()) {
            System.out.println("  今天没有待完成的DDL，好耶！");
        } else {
            tasks.forEach(t -> System.out.println("  " + t));
            System.out.println("\n  共 " + tasks.size() + " 个DDL等待完成");
        }
    }

    public void showAllTasks() {
        List<Task> tasks = dao.getAllTasks();
        printHeader(" 全部任务 ");
        if (tasks.isEmpty()) {
            System.out.println("  还没有任何任务");
        } else {
            tasks.forEach(t -> System.out.println("  " + t));
            System.out.println("\n  共 " + tasks.size() + " 个任务");
        }
    }

    public void addTask() {
        printHeader(" 添加新任务 ");
        System.out.print("  标题: ");
        String title = scanner.nextLine().trim();
        if (title.isEmpty()) { System.out.println("  [取消] 标题不能为空"); return; }

        System.out.print("  描述 (可选): ");
        String desc = scanner.nextLine().trim();

        LocalDateTime deadline = null;
        while (deadline == null) {
            System.out.print("  截止时间 (yyyy-MM-dd HH:mm): ");
            String input = scanner.nextLine().trim();
            try {
                deadline = LocalDateTime.parse(input, FMT);
            } catch (Exception e) {
                System.out.println("  [错误] 格式不正确，示例: 2026-06-02 23:59");
            }
        }

        String priority = promptChoice("  优先级 (H=高 / M=中 / L=低) [M]: ", "M", "H", "M", "L");
        priority = mapPriority(priority);

        System.out.print("  分类 [默认]: ");
        String category = scanner.nextLine().trim();
        if (category.isEmpty()) category = "默认";

        String recurring = promptChoice("  周期 (N=不重复 / D=每日 / W=每周 / M=每月) [N]: ", "N", "N", "D", "W", "M");
        recurring = mapRecurring(recurring);

        Task task = new Task(title, desc, deadline, priority, category);
        task.setRecurring(recurring);
        int id = dao.addTask(task);
        if (id > 0) {
            String rlabel = task.getRecurringLabel();
            System.out.println("  [OK] 任务 #" + id + " 已添加" + (rlabel.isEmpty() ? "" : " (" + rlabel + ")"));
        }
    }

    public void editTask() {
        printHeader(" 编辑任务 ");
        Task task = selectTask();
        if (task == null) return;

        System.out.print("  新标题 [" + task.getTitle() + "]: ");
        String title = scanner.nextLine().trim();
        if (!title.isEmpty()) task.setTitle(title);

        System.out.print("  新描述 [" + (task.getDescription() == null ? "" : task.getDescription()) + "]: ");
        String desc = scanner.nextLine().trim();
        if (!desc.isEmpty()) task.setDescription(desc);

        System.out.print("  新截止时间 [" + task.getDeadlineStr() + "]: ");
        String ds = scanner.nextLine().trim();
        if (!ds.isEmpty()) {
            try { task.setDeadline(LocalDateTime.parse(ds, FMT)); }
            catch (Exception e) { System.out.println("  [警告] 日期格式错误，未修改"); }
        }

        String priority = promptChoice("  新优先级 (H/M/L) [" + task.getPriority().charAt(0) + "]: ",
                task.getPriority().charAt(0) + "", "H", "M", "L");
        task.setPriority(mapPriority(priority));

        System.out.print("  新分类 [" + task.getCategory() + "]: ");
        String cat = scanner.nextLine().trim();
        if (!cat.isEmpty()) task.setCategory(cat);

        System.out.print("  新周期 (N/D/W/M) [" + task.getRecurring().charAt(0) + "]: ");
        String rec = scanner.nextLine().trim().toUpperCase();
        if (!rec.isEmpty() && "NDWM".contains(rec)) task.setRecurring(mapRecurring(rec));

        if (dao.updateTask(task)) System.out.println("  [OK] 任务 #" + task.getId() + " 已更新");
    }

    public void deleteTask() {
        printHeader(" 删除任务 ");
        Task task = selectTask();
        if (task == null) return;
        System.out.print("  确认删除任务 #" + task.getId() + " [" + task.getTitle() + "]? (y/N): ");
        String confirm = scanner.nextLine().trim();
        if ("y".equalsIgnoreCase(confirm) || "yes".equalsIgnoreCase(confirm)) {
            if (dao.deleteTask(task.getId())) System.out.println("  [OK] 已删除");
        } else {
            System.out.println("  [取消]");
        }
    }

    public void markComplete() {
        printHeader(" 标记完成 ");
        Task task = selectTask();
        if (task == null) return;
        if (dao.markComplete(task.getId())) System.out.println("  [OK] 任务 #" + task.getId() + " 已标记完成 ✓");
    }

    public void showOverdueAlert() {
        List<Task> overdue = dao.getOverdueTasks();
        if (!overdue.isEmpty()) {
            System.out.println("\n!!! ========================================");
            System.out.println("  ⚠ 警告：以下 " + overdue.size() + " 个任务已逾期！");
            System.out.println("!!! ========================================");
            overdue.forEach(t -> System.out.println("    " + t));
            System.out.println("!!! ========================================\n");
        }
    }

    public void showOverdueTasks() {
        List<Task> tasks = dao.getOverdueTasks();
        printHeader(" 逾期任务 ");
        if (tasks.isEmpty()) {
            System.out.println("  没有逾期任务，很好！");
        } else {
            tasks.forEach(t -> System.out.println("  " + t));
            System.out.println("\n  共 " + tasks.size() + " 个任务已逾期，请尽快处理！");
        }
    }

    public void showStats() {
        int[] s = dao.getStats();
        printHeader(" 统计面板 ");
        int total = s[0], completed = s[1], pending = s[2], overdue = s[3];
        System.out.println("  总任务数:   " + total);
        System.out.println("  已完成:     " + completed);
        System.out.println("  待完成:     " + pending);
        System.out.println("  逾期未完成: " + overdue);
        if (total > 0) {
            double rate = completed * 100.0 / total;
            String bar = "█".repeat((int) (rate / 5)) + "░".repeat(20 - (int) (rate / 5));
            System.out.printf("  完成率:     %.1f%%  %s%n", rate, bar);
        }
        System.out.println();
    }

    public void filterTasks() {
        printHeader(" 筛选任务 ");
        System.out.println("  1. 按分类筛选");
        System.out.println("  2. 按优先级筛选");
        System.out.print("  选择: ");
        String choice = scanner.nextLine().trim();

        if ("1".equals(choice)) {
            List<String> cats = dao.getAllCategories();
            if (cats.isEmpty()) { System.out.println("  暂无分类"); return; }
            System.out.println("  已有分类: " + String.join(", ", cats));
            System.out.print("  输入分类: ");
            String cat = scanner.nextLine().trim();
            if (!cat.isEmpty()) {
                List<Task> tasks = dao.getTasksByCategory(cat);
                printTaskList(tasks, "分类: " + cat);
            }
        } else if ("2".equals(choice)) {
            String p = promptChoice("  优先级 (H/M/L): ", "M", "H", "M", "L");
            List<Task> tasks = dao.getTasksByPriority(mapPriority(p));
            printTaskList(tasks, "优先级: " + mapPriority(p));
        }
    }

    private Task selectTask() {
        List<Task> tasks = dao.getAllTasks();
        if (tasks.isEmpty()) { System.out.println("  还没有任何任务"); return null; }
        tasks.forEach(t -> System.out.println("  " + t));
        System.out.print("  输入任务ID: ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            Task task = dao.getById(id);
            if (task == null) System.out.println("  [错误] 未找到该任务");
            return task;
        } catch (NumberFormatException e) {
            System.out.println("  [取消] 无效ID");
            return null;
        }
    }

    private void printTaskList(List<Task> tasks, String label) {
        printHeader(" " + label + " ");
        if (tasks.isEmpty()) {
            System.out.println("  无匹配结果");
        } else {
            tasks.forEach(t -> System.out.println("  " + t));
            System.out.println("\n  共 " + tasks.size() + " 个任务");
        }
    }

    private String mapRecurring(String input) {
        switch (input.toUpperCase()) {
            case "D": case "DAILY": return "DAILY";
            case "W": case "WEEKLY": return "WEEKLY";
            case "M": case "MONTHLY": return "MONTHLY";
            default: return "NONE";
        }
    }

    private String mapPriority(String input) {
        switch (input.toUpperCase()) {
            case "H": case "HIGH": return "HIGH";
            case "L": case "LOW": return "LOW";
            default: return "MEDIUM";
        }
    }

    private String promptChoice(String prompt, String defaultValue, String... valid) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim().toUpperCase();
        for (String v : valid) { if (v.equals(input)) return input; }
        return defaultValue;
    }

    private void printHeader(String title) {
        System.out.println("\n" + "=".repeat(20) + title + "=".repeat(20));
    }
}
