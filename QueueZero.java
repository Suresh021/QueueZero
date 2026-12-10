import java.io.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class QueueZero {
    enum Priority {
        EMERGENCY(120), SENIOR(15), NORMAL(0);
        final int bonusMin;
        Priority(int b) { bonusMin = b; }
    }

    enum Status { WAITING, SERVING, DONE, SKIPPED, CANCELLED }

    static class Token implements Serializable {
        final String id, name, phone;
        final Priority priority;
        final LocalDateTime issuedAt;
        final int travelMin;
        Status status = Status.WAITING;
        LocalDateTime calledAt, finishedAt;
        int counter;
        boolean alerted;

        Token(String id, String name, String phone, Priority p, int travelMin, LocalDateTime now) {
            this.id = id; this.name = name; this.phone = phone;
            this.priority = p; this.travelMin = travelMin; this.issuedAt = now;
        }

        LocalDateTime rank() { return issuedAt.minusMinutes(priority.bonusMin); }
    }

    static class ServiceQueue implements Serializable {
        final String name, prefix;
        final int counterCount;
        double avgServiceMin;
        int nextNo = 1;
        final List<Token> tokens = new ArrayList<>();
        final Token[] serving;

        ServiceQueue(String name, String prefix, int counters, double avgServiceMin) {
            this.name = name; this.prefix = prefix;
            this.counterCount = counters; this.avgServiceMin = avgServiceMin;
            this.serving = new Token[counters];
        }

        Token issue(String who, String phone, Priority p, int travel, LocalDateTime now) {
            Token t = new Token(String.format("%s-%03d", prefix, nextNo++), who, phone, p, travel, now);
            tokens.add(t);
            return t;
        }

        List<Token> waiting() {
            List<Token> w = new ArrayList<>();
            for (Token t : tokens) if (t.status == Status.WAITING) w.add(t);
            w.sort(Comparator.comparing(Token::rank).thenComparing(t -> t.issuedAt));
            return w;
        }

        Token find(String id) {
            for (Token t : tokens) if (t.id.equalsIgnoreCase(id)) return t;
            return null;
        }

        LocalDateTime estimateStart(Token target, LocalDateTime now) {
            long perTokenSec = Math.max(30, Math.round(avgServiceMin * 60));
            LocalDateTime[] free = new LocalDateTime[counterCount];
            for (int i = 0; i < counterCount; i++) {
                if (serving[i] == null) free[i] = now;
                else {
                    LocalDateTime done = serving[i].calledAt.plusSeconds(perTokenSec);
                    free[i] = done.isBefore(now) ? now : done;
                }
            }
            for (Token t : waiting()) {
                int best = 0;
                for (int i = 1; i < counterCount; i++) if (free[i].isBefore(free[best])) best = i;
                if (t == target) return free[best];
                free[best] = free[best].plusSeconds(perTokenSec);
            }
            return now;
        }

        Token callNext(int counter, LocalDateTime now) {
            if (serving[counter] != null) return null;
            List<Token> w = waiting();
            if (w.isEmpty()) return null;
            Token t = w.get(0);
            t.status = Status.SERVING; t.calledAt = now; t.counter = counter + 1;
            serving[counter] = t;
            return t;
        }

        Token finish(int counter, Status end, LocalDateTime now) {
            Token t = serving[counter];
            if (t == null) return null;
            t.status = end; t.finishedAt = now;
            serving[counter] = null;
            if (end == Status.DONE) {   // learn from reality: moving average
                double actual = Duration.between(t.calledAt, now).getSeconds() / 60.0;
                avgServiceMin = Math.max(0.5, 0.7 * avgServiceMin + 0.3 * actual);
            }
            return t;
        }
    }

    static class State implements Serializable {
        final List<ServiceQueue> queues = new ArrayList<>();
        long clockOffsetSec = 0;
    }

    static final String FILE = "queuezero.dat";
    static final int BUFFER_MIN = 5;       
    static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    static State state;
    static final Scanner in = new Scanner(System.in);

    static LocalDateTime now() { return LocalDateTime.now().plusSeconds(state.clockOffsetSec); }
    static String fmt(LocalDateTime t) { return t.format(HM); }

    public static void main(String[] args) {
        state = load();
        System.out.println("=== QueueZero : Virtual Queue Manager ===");
        boolean run = true;
        while (run) {
            checkAlerts();
            menu();
            switch (ask("Choose")) {
                case "1": takeToken(); break;
                case "2": status(); break;
                case "3": cancel(); break;
                case "4": callNext(); break;
                case "5": finish(Status.DONE); break;
                case "6": finish(Status.SKIPPED); break;
                case "7": board(); break;
                case "8": advance(); break;
                case "9": stats(); break;
                case "0": save(); System.out.println("Saved. Goodbye!"); run = false; break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    static void menu() {
        System.out.println("\nTime now: " + fmt(now()) + (state.clockOffsetSec != 0 ? "  (simulated)" : ""));
        System.out.println("--- Customer ---          --- Staff ---\n"
                + "1. Take a token           4. Call next customer\n"
                + "2. Check my token         5. Complete current service\n"
                + "3. Cancel my token        6. Skip (no-show)\n"
                + "--- General ---\n"
                + "7. Live board   8. Advance time (demo)   9. Statistics   0. Save & exit");
    }

    static void takeToken() {
        ServiceQueue q = pickQueue();
        if (q == null) return;
        String name = ask("Your name");
        String phone = ask("Phone number");
        int travel = askInt("Travel time to reach here (minutes)", 0, 300);
        String cat = ask("Category: 1) Normal  2) Senior citizen / disabled  3) Emergency");
        Priority p = cat.equals("2") ? Priority.SENIOR
                : cat.equals("3") ? Priority.EMERGENCY : Priority.NORMAL;
        Token t = q.issue(name, phone, p, travel, now());
        System.out.println("\nToken issued: " + t.id + "  (" + q.name + ")");
        describe(q, t);
    }

    static void status() {
        Token[] hit = locate(ask("Enter token id (e.g. OPD-001)"));
        if (hit == null) return;
        describe(queueOf(hit[0]), hit[0]);
    }

    static void cancel() {
        Token[] hit = locate(ask("Enter token id to cancel"));
        if (hit == null) return;
        if (hit[0].status != Status.WAITING) { System.out.println("Only WAITING tokens can be cancelled."); return; }
        hit[0].status = Status.CANCELLED;
        hit[0].finishedAt = now();
        System.out.println("Token " + hit[0].id + " cancelled. Thanks for freeing the slot!");
    }

    /** Prints position, wait estimate and the personalised "leave at" time. */
    static void describe(ServiceQueue q, Token t) {
        System.out.println("Name: " + t.name + " | Category: " + t.priority + " | Status: " + t.status);
        switch (t.status) {
            case WAITING: {
                LocalDateTime start = q.estimateStart(t, now());
                long wait = Math.max(0, Duration.between(now(), start).toMinutes());
                int ahead = q.waiting().indexOf(t);
                LocalDateTime leaveBy = start.minusMinutes(t.travelMin + BUFFER_MIN);
                System.out.println("People ahead of you: " + ahead);
                System.out.println("Estimated turn: " + fmt(start) + "  (about " + wait + " min from now)");
                if (!now().isBefore(leaveBy)) System.out.println(">>> LEAVE NOW to reach on time! <<<");
                else System.out.println("Leave home at: " + fmt(leaveBy)
                        + "  (travel " + t.travelMin + " min + " + BUFFER_MIN + " min buffer)");
                System.out.println("Estimates change as people arrive, cancel or are served.");
                break;
            }
            case SERVING:
                System.out.println("It's your turn! Please go to counter " + t.counter + ".");
                break;
            default:
                System.out.println("This token is closed.");
        }
    }
    static void callNext() {
        ServiceQueue q = pickQueue();
        if (q == null) return;
        int c = askInt("Counter number (1-" + q.counterCount + ")", 1, q.counterCount) - 1;
        if (q.serving[c] != null) { System.out.println("Counter " + (c + 1) + " is busy with " + q.serving[c].id); return; }
        Token t = q.callNext(c, now());
        if (t == null) System.out.println("Nobody is waiting.");
        else System.out.println("NOW SERVING: " + t.id + " (" + t.name + ") at counter " + (c + 1)
                + "  [SMS to " + t.phone + ": it's your turn!]");
    }

    static void finish(Status end) {
        ServiceQueue q = pickQueue();
        if (q == null) return;
        int c = askInt("Counter number (1-" + q.counterCount + ")", 1, q.counterCount) - 1;
        Token t = q.finish(c, end, now());
        if (t == null) { System.out.println("Counter " + (c + 1) + " is idle."); return; }
        System.out.println(t.id + " marked " + end + ". Average service time is now "
                + String.format("%.1f", q.avgServiceMin) + " min.");
    }
    static void board() {
        for (ServiceQueue q : state.queues) {
            System.out.println("\n[" + q.name + "]  avg service " + String.format("%.1f", q.avgServiceMin)
                    + " min | waiting: " + q.waiting().size());
            for (int i = 0; i < q.counterCount; i++) {
                Token s = q.serving[i];
                System.out.println("  Counter " + (i + 1) + ": " + (s == null ? "free" : s.id + " (" + s.name + ")"));
            }
            List<Token> w = q.waiting();
            if (!w.isEmpty()) {
                StringBuilder sb = new StringBuilder("  Next up: ");
                for (int i = 0; i < Math.min(5, w.size()); i++)
                    sb.append(w.get(i).id).append(w.get(i).priority != Priority.NORMAL ? "*" : "").append("  ");
                System.out.println(sb + (w.size() > 5 ? "..." : "") + "   (* = priority)");
            }
        }
    }

    static void advance() {
        int m = askInt("Advance clock by how many minutes", 1, 600);
        state.clockOffsetSec += m * 60L;
        System.out.println("Clock moved forward " + m + " min.");
    }

    static void stats() {
        for (ServiceQueue q : state.queues) {
            int done = 0, skipped = 0, cancelled = 0; long waitSec = 0;
            for (Token t : q.tokens) {
                if (t.status == Status.DONE) {
                    done++;
                    waitSec += Duration.between(t.issuedAt, t.calledAt).getSeconds();
                } else if (t.status == Status.SKIPPED) skipped++;
                else if (t.status == Status.CANCELLED) cancelled++;
            }
            System.out.printf("%s: issued %d | served %d | skipped %d | cancelled %d | avg wait %.1f min%n",
                    q.name, q.tokens.size(), done, skipped, cancelled, done == 0 ? 0 : waitSec / 60.0 / done);
        }
    }
    static void checkAlerts() {
        for (ServiceQueue q : state.queues)
            for (Token t : q.waiting()) {
                if (t.alerted) continue;
                LocalDateTime leaveBy = q.estimateStart(t, now()).minusMinutes(t.travelMin + BUFFER_MIN);
                if (!now().isBefore(leaveBy)) {
                    t.alerted = true;
                    System.out.println("\n[SMS to " + t.phone + "] Hi " + t.name + ", token " + t.id
                            + ": time to leave now! Your turn is around " + fmt(q.estimateStart(t, now())) + ".");
                }
            }
    }
    static ServiceQueue pickQueue() {
        for (int i = 0; i < state.queues.size(); i++)
            System.out.println("  " + (i + 1) + ". " + state.queues.get(i).name);
        int n = askInt("Select service", 1, state.queues.size());
        return state.queues.get(n - 1);
    }

    static Token[] locate(String id) {
        for (ServiceQueue q : state.queues) {
            Token t = q.find(id);
            if (t != null) return new Token[]{t};
        }
        System.out.println("Token not found.");
        return null;
    }

    static ServiceQueue queueOf(Token t) {
        for (ServiceQueue q : state.queues) if (q.tokens.contains(t)) return q;
        return null;
    }

    static String ask(String prompt) {
        System.out.print(prompt + ": ");
        return in.hasNextLine() ? in.nextLine().trim() : "0";   // end of input -> exit cleanly
    }

    static int askInt(String prompt, int min, int max) {
        while (true) {
            try {
                int v = Integer.parseInt(ask(prompt));
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) { }
            System.out.println("Please enter a number between " + min + " and " + max + ".");
        }
    }
    static State load() {
        try (ObjectInputStream o = new ObjectInputStream(new FileInputStream(FILE))) {
            System.out.println("Loaded saved data from " + FILE);
            return (State) o.readObject();
        } catch (Exception e) {
            State s = new State();
            s.queues.add(new ServiceQueue("Hospital OPD", "OPD", 2, 8));
            s.queues.add(new ServiceQueue("Bank Services", "BNK", 3, 5));
            s.queues.add(new ServiceQueue("Passport Office", "PSP", 2, 12));
            return s;
        }
    }

    static void save() {
        try (ObjectOutputStream o = new ObjectOutputStream(new FileOutputStream(FILE))) {
            o.writeObject(state);
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }
}
