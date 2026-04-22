import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.nio.charset.StandardCharsets;


// ─── DSA: Linked List Node ───────────────────────────────────────────────────
class Node {
    String accountNumber;
    double balance;
    String holderName;
    Node next;

    Node(String accountNumber, String holderName, double balance) {
        this.accountNumber = accountNumber;
        this.holderName    = holderName;
        this.balance       = balance;
        this.next          = null;
    }
}

// ─── DSA: Singly Linked List (transaction log) ───────────────────────────────
class LinkedList {
    Node head;
    int size;

    LinkedList() { head = null; size = 0; }

    void append(String accountNumber, String holderName, double balance) {
        Node newNode = new Node(accountNumber, holderName, balance);
        if (head == null) { head = newNode; }
        else {
            Node curr = head;
            while (curr.next != null) curr = curr.next;
            curr.next = newNode;
        }
        size++;
    }

    Node find(String accountNumber) {
        Node curr = head;
        while (curr != null) {
            if (curr.accountNumber.equals(accountNumber)) return curr;
            curr = curr.next;
        }
        return null;
    }

    List<Map<String, Object>> toList() {
        List<Map<String, Object>> result = new ArrayList<>();
        Node curr = head;
        while (curr != null) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("accountNumber", curr.accountNumber);
            m.put("holderName", curr.holderName);
            m.put("balance", curr.balance);
            result.add(m);
            curr = curr.next;
        }
        return result;
    }
}

// ─── DSA: BST Node (for sorted account lookup by account number) ──────────────
class TreeNode {
    String accountNumber;
    double balance;
    String holderName;
    TreeNode left, right;

    TreeNode(String accountNumber, String holderName, double balance) {
        this.accountNumber = accountNumber;
        this.holderName    = holderName;
        this.balance       = balance;
    }
}

// ─── DSA: Binary Search Tree ──────────────────────────────────────────────────
class BST {
    TreeNode root;

    TreeNode insert(TreeNode node, String accNum, String holderName, double balance) {
        if (node == null) return new TreeNode(accNum, holderName, balance);
        int cmp = accNum.compareTo(node.accountNumber);
        if (cmp < 0)       node.left  = insert(node.left,  accNum, holderName, balance);
        else if (cmp > 0)  node.right = insert(node.right, accNum, holderName, balance);
        else { node.balance = balance; node.holderName = holderName; }
        return node;
    }

    void insert(String accNum, String holderName, double balance) {
        root = insert(root, accNum, holderName, balance);
    }

    TreeNode search(TreeNode node, String accNum) {
        if (node == null || node.accountNumber.equals(accNum)) return node;
        return accNum.compareTo(node.accountNumber) < 0
            ? search(node.left, accNum)
            : search(node.right, accNum);
    }

    TreeNode search(String accNum) { return search(root, accNum); }

    void updateBalance(String accNum, double newBalance) {
        TreeNode node = search(accNum);
        if (node != null) node.balance = newBalance;
    }

    void inOrder(TreeNode node, List<Map<String, Object>> result) {
        if (node == null) return;
        inOrder(node.left, result);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("accountNumber", node.accountNumber);
        m.put("holderName", node.holderName);
        m.put("balance", node.balance);
        result.add(m);
        inOrder(node.right, result);
    }
}

// ─── Transaction Log Entry ────────────────────────────────────────────────────
class Transaction {
    String type;
    String fromAccount;
    String toAccount;
    double amount;
    String timestamp;

    Transaction(String type, String from, String to, double amount) {
        this.type        = type;
        this.fromAccount = from;
        this.toAccount   = to;
        this.amount      = amount;
        this.timestamp   = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                              .format(new Date());
    }

    Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("from", fromAccount);
        m.put("to", toAccount);
        m.put("amount", amount);
        m.put("timestamp", timestamp);
        return m;
    }
}

// ─── Bank Class (core banking logic) ─────────────────────────────────────────
class Bank {
    private LinkedList accountList = new LinkedList();   // linear DS
    private BST        accountTree = new BST();          // non-linear DS
    private List<Transaction> transactionLog = new ArrayList<>();

    // Task 4: Add new account
    public Map<String, Object> addAccount(String accountNumber, String holderName, double initialBalance) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (accountList.find(accountNumber) != null) {
            response.put("success", false);
            response.put("message", "Account " + accountNumber + " already exists.");
            return response;
        }
        accountList.append(accountNumber, holderName, initialBalance);
        accountTree.insert(accountNumber, holderName, initialBalance);
        transactionLog.add(new Transaction("ACCOUNT_CREATED", accountNumber, "-", initialBalance));
        response.put("success", true);
        response.put("message", "Account created successfully.");
        response.put("account", Map.of(
            "accountNumber", accountNumber,
            "holderName", holderName,
            "balance", initialBalance
        ));
        return response;
    }

    // Task 5: Check balance
    public Map<String, Object> checkBalance(String accountNumber) {
        Map<String, Object> response = new LinkedHashMap<>();
        // O(log n) BST lookup
        TreeNode node = accountTree.search(accountNumber);
        if (node == null) {
            response.put("success", false);
            response.put("message", "Account not found.");
            return response;
        }
        response.put("success", true);
        response.put("accountNumber", node.accountNumber);
        response.put("holderName", node.holderName);
        response.put("balance", node.balance);
        return response;
    }

    // Task 5: Transfer funds
    public Map<String, Object> transfer(String fromAcc, String toAcc, double amount) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (amount <= 0) {
            response.put("success", false);
            response.put("message", "Transfer amount must be positive.");
            return response;
        }
        Node fromNode = accountList.find(fromAcc);
        Node toNode   = accountList.find(toAcc);
        if (fromNode == null) { response.put("success", false); response.put("message", "Source account not found.");      return response; }
        if (toNode   == null) { response.put("success", false); response.put("message", "Destination account not found."); return response; }
        if (fromNode.balance < amount) {
            response.put("success", false);
            response.put("message", "Insufficient funds. Available: $" + String.format("%.2f", fromNode.balance));
            return response;
        }
        fromNode.balance -= amount;
        toNode.balance   += amount;
        accountTree.updateBalance(fromAcc, fromNode.balance);
        accountTree.updateBalance(toAcc,   toNode.balance);
        transactionLog.add(new Transaction("TRANSFER", fromAcc, toAcc, amount));
        response.put("success", true);
        response.put("message", String.format("Transferred $%.2f from %s to %s.", amount, fromAcc, toAcc));
        response.put("newFromBalance", fromNode.balance);
        response.put("newToBalance",   toNode.balance);
        return response;
    }

    public List<Map<String, Object>> getAllAccounts() {
        return accountList.toList();
    }

    public List<Map<String, Object>> getTransactions() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Transaction t : transactionLog) list.add(t.toMap());
        Collections.reverse(list);
        return list;
    }

    public Map<String, Object> deposit(String accountNumber, double amount) {
        Map<String, Object> response = new LinkedHashMap<>();
        Node node = accountList.find(accountNumber);
        if (node == null) { response.put("success", false); response.put("message", "Account not found."); return response; }
        if (amount <= 0)  { response.put("success", false); response.put("message", "Amount must be positive."); return response; }
        node.balance += amount;
        accountTree.updateBalance(accountNumber, node.balance);
        transactionLog.add(new Transaction("DEPOSIT", accountNumber, accountNumber, amount));
        response.put("success", true);
        response.put("message", String.format("Deposited $%.2f to account %s.", amount, accountNumber));
        response.put("newBalance", node.balance);
        return response;
    }

    public Map<String, Object> withdraw(String accountNumber, double amount) {
        Map<String, Object> response = new LinkedHashMap<>();
        Node node = accountList.find(accountNumber);
        if (node == null) { response.put("success", false); response.put("message", "Account not found."); return response; }
        if (amount <= 0)  { response.put("success", false); response.put("message", "Amount must be positive."); return response; }
        if (node.balance < amount) { response.put("success", false); response.put("message", "Insufficient funds."); return response; }
        node.balance -= amount;
        accountTree.updateBalance(accountNumber, node.balance);
        transactionLog.add(new Transaction("WITHDRAWAL", accountNumber, accountNumber, amount));
        response.put("success", true);
        response.put("message", String.format("Withdrew $%.2f from account %s.", amount, accountNumber));
        response.put("newBalance", node.balance);
        return response;
    }
}

// ─── HTTP Server ──────────────────────────────────────────────────────────────
public class BankingSystem {

    static Bank bank = new Bank();

    public static void main(String[] args) throws Exception {
        // Seed some accounts
        bank.addAccount("ACC001", "Alice Johnson", 5000.00);
        bank.addAccount("ACC002", "Bob Smith",     3200.00);
        bank.addAccount("ACC003", "Carol White",   8750.50);

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/api/accounts",      BankingSystem::handleAccounts);
        server.createContext("/api/account/add",   BankingSystem::handleAdd);
        server.createContext("/api/balance",        BankingSystem::handleBalance);
        server.createContext("/api/transfer",       BankingSystem::handleTransfer);
        server.createContext("/api/deposit",        BankingSystem::handleDeposit);
        server.createContext("/api/withdraw",       BankingSystem::handleWithdraw);
        server.createContext("/api/transactions",   BankingSystem::handleTransactions);

        server.setExecutor(null);
        server.start();
        System.out.println("Express Banking System running on http://localhost:8080");
    }

    static void addCORS(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().add("Access-Control-Allow-Origin",  "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        ex.getResponseHeaders().add("Content-Type", "application/json");
    }

    static String readBody(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    static void sendResponse(HttpExchange ex, Map<String, Object> data) throws IOException {
        addCORS(ex);
        String json = mapToJson(data);
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }

    static void sendListResponse(HttpExchange ex, List<Map<String, Object>> data) throws IOException {
        addCORS(ex);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < data.size(); i++) {
            sb.append(mapToJson(data.get(i)));
            if (i < data.size() - 1) sb.append(",");
        }
        sb.append("]");
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }

    static String mapToJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        int i = 0;
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (i++ > 0) sb.append(",");
            sb.append("\"").append(e.getKey()).append("\":");
            Object v = e.getValue();
            if (v instanceof String)  sb.append("\"").append(v).append("\"");
            else if (v instanceof Map) sb.append(mapToJson((Map<String, Object>) v));
            else sb.append(v);
        }
        sb.append("}");
        return sb.toString();
    }

    static Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null) return params;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) params.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return params;
    }

    static Map<String, String> parseJsonBody(String body) {
        Map<String, String> map = new HashMap<>();
        body = body.trim().replaceAll("[{}\"]", "");
        for (String pair : body.split(",")) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2) map.put(kv[0].trim(), kv[1].trim());
        }
        return map;
    }

    static void handleAccounts(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("OPTIONS")) { addCORS(ex); ex.sendResponseHeaders(200, -1); return; }
        sendListResponse(ex, bank.getAllAccounts());
    }

    static void handleAdd(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("OPTIONS")) { addCORS(ex); ex.sendResponseHeaders(200, -1); return; }
        Map<String, String> body = parseJsonBody(readBody(ex));
        String acc  = body.getOrDefault("accountNumber", "");
        String name = body.getOrDefault("holderName", "");
        double bal  = Double.parseDouble(body.getOrDefault("balance", "0"));
        sendResponse(ex, bank.addAccount(acc, name, bal));
    }

    static void handleBalance(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("OPTIONS")) { addCORS(ex); ex.sendResponseHeaders(200, -1); return; }
        Map<String, String> params = parseQuery(ex.getRequestURI().getQuery());
        sendResponse(ex, bank.checkBalance(params.getOrDefault("account", "")));
    }

    static void handleTransfer(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("OPTIONS")) { addCORS(ex); ex.sendResponseHeaders(200, -1); return; }
        Map<String, String> body = parseJsonBody(readBody(ex));
        String from   = body.getOrDefault("from", "");
        String to     = body.getOrDefault("to", "");
        double amount = Double.parseDouble(body.getOrDefault("amount", "0"));
        sendResponse(ex, bank.transfer(from, to, amount));
    }

    static void handleDeposit(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("OPTIONS")) { addCORS(ex); ex.sendResponseHeaders(200, -1); return; }
        Map<String, String> body = parseJsonBody(readBody(ex));
        double amount = Double.parseDouble(body.getOrDefault("amount", "0"));
        sendResponse(ex, bank.deposit(body.getOrDefault("account", ""), amount));
    }

    static void handleWithdraw(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("OPTIONS")) { addCORS(ex); ex.sendResponseHeaders(200, -1); return; }
        Map<String, String> body = parseJsonBody(readBody(ex));
        double amount = Double.parseDouble(body.getOrDefault("amount", "0"));
        sendResponse(ex, bank.withdraw(body.getOrDefault("account", ""), amount));
    }

    static void handleTransactions(HttpExchange ex) throws IOException {
        if (ex.getRequestMethod().equals("OPTIONS")) { addCORS(ex); ex.sendResponseHeaders(200, -1); return; }
        sendListResponse(ex, bank.getTransactions());
    }
}
