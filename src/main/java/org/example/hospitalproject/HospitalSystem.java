package org.example.hospitalproject;


import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * WIA1002 Data Structure Group Project (Sem I 2025/2026)
 * Hospital Patient Management & Triage System
 *
 * REQUIREMENTS COVERED (see project PDF):
 * - Custom generic Linked List (no Java built-in collections for Part A & B)
 * - Part A: Normal Admissions Queue (FIFO)
 * - Part B: Emergency Triage Priority Queue (severity 1..5, 1 is highest priority)
 * - Part C: Ambulance Dispatch Graph with Dijkstra's algorithm
 * - Part D: Console UI menus
 * - File I/O persistence for: patients.txt, patients-emergency.txt, hospitals.txt, hospital-graph.txt
 *
 * Sample data (matches the provided files; comma-separated):
 * patients.txt:
 *   Ahmad bin Ismail,34,M,75.5
 * patients-emergency.txt:
 *   Lim Guan Hock,55,M,77.0,1
 * hospitals.txt:
 *   Hospital Kuala Lumpur,Jalan Pahang KL,45
 * hospital-graph.txt:
 *   Hospital Kuala Lumpur,Pusat Perubatan Universiti Malaya,15.0
 */
public class HospitalSystem {

    // Default file names expected in the working directory.
    // If not found, the program also tries "/mnt/data/<filename>" (useful in some lab environments).
    private static final String PATIENTS_FILE = "C:\\Users\\User\\Downloads\\patients.txt";
    private static final String EMERGENCY_FILE = "C:\\Users\\User\\Downloads\\patients-emergency.txt";
    private static final String HOSPITALS_FILE = "C:\\Users\\User\\Downloads\\hospitals.txt";
    private static final String GRAPH_FILE = "C:\\Users\\User\\Downloads\\hospital-graph.txt";

    private final Scanner scanner;

    private final QueueNormal normalQueue;
    private final PriorityQueueEmergency emergencyQueue;

    private final List<Hospital> hospitals;               // Part C only (built-in List allowed)
    private final Map<String, Hospital> hospitalByName;   // Part C only
    private final Graph graph;                            // Part C only

    // Track actual resolved paths used for read/write.
    private final String patientsPath;
    private final String emergencyPath;
    private final String hospitalsPath;
    private final String graphPath;

    public HospitalSystem() {
        this.scanner = new Scanner(System.in);
        this.normalQueue = new QueueNormal();
        this.emergencyQueue = new PriorityQueueEmergency();
        this.hospitals = new ArrayList<>();
        this.hospitalByName = new HashMap<>();
        this.graph = new Graph();

        this.patientsPath = resolvePath(PATIENTS_FILE);
        this.emergencyPath = resolvePath(EMERGENCY_FILE);
        this.hospitalsPath = resolvePath(HOSPITALS_FILE);
        this.graphPath = resolvePath(GRAPH_FILE);
    }

    public static void main(String[] args) {
        HospitalSystem app = new HospitalSystem();
        app.loadAll();
        app.mainMenuLoop();
        System.out.println("\nGoodbye!");
    }

    /**
     * Attempts to resolve a file path.
     * 1) current working directory: <filename>
     * 2) /mnt/data/<filename>
     * If not found, returns <filename> anyway (so user can create it later).
     */
    private static String resolvePath(String filename) {
        File f1 = new File(filename);
        if (f1.exists() && f1.isFile()) return f1.getPath();
        File f2 = new File("/mnt/data/" + filename);
        if (f2.exists() && f2.isFile()) return f2.getPath();
        return filename;
    }

    private void loadAll() {
        System.out.println("Loading data files...");

        // Part A & B use custom linked list internally.
        boolean loadedNormal = normalQueue.loadFromFile(patientsPath);
        boolean loadedEmergency = emergencyQueue.loadFromFile(emergencyPath);

        // Part C
        boolean loadedHospitals = loadHospitals(hospitalsPath);
        boolean loadedGraph = loadGraph(graphPath);

        System.out.println("\nLoad summary:");
        System.out.println("- Normal patients loaded:    " + (loadedNormal ? "YES" : "NO") + " (" + patientsPath + ")");
        System.out.println("- Emergency patients loaded: " + (loadedEmergency ? "YES" : "NO") + " (" + emergencyPath + ")");
        System.out.println("- Hospitals loaded:          " + (loadedHospitals ? "YES" : "NO") + " (" + hospitalsPath + ")");
        System.out.println("- Hospital graph loaded:     " + (loadedGraph ? "YES" : "NO") + " (" + graphPath + ")");
    }

    // -------------------- MENU SYSTEM (Part D) --------------------

    private void mainMenuLoop() {
        while (true) {
            System.out.println("\n============================");
            System.out.println(" Hospital Patient Management");
            System.out.println("============================");
            System.out.println("1) Normal Admissions (Queue)");
            System.out.println("2) Emergency Triage (Priority Queue)");
            System.out.println("3) Ambulance Dispatch (Graph + Dijkstra)");
            System.out.println("0) Exit");

            int choice = readInt("Choose an option: ", 0, 3);
            switch (choice) {
                case 1 -> normalAdmissionsMenu();
                case 2 -> emergencyTriageMenu();
                case 3 -> ambulanceDispatchMenu();
                case 0 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void normalAdmissionsMenu() {
        while (true) {
            System.out.println("\n----------------------------");
            System.out.println(" Normal Admissions (Queue)");
            System.out.println("----------------------------");
            System.out.println("1) View patients in queue");
            System.out.println("2) Add new patient");
            System.out.println("3) Discharge patient (remove front)");
            System.out.println("4) Save to file");
            System.out.println("0) Back");

            int choice = readInt("Choose an option: ", 0, 4);
            switch (choice) {
                case 1 -> {
                    System.out.println("\nCurrent Normal Queue (FIFO):");
                    normalQueue.print();
                }
                case 2 -> {
                    NormalPatient p = inputNormalPatient();
                    normalQueue.enqueue(p);
                    System.out.println("Added: " + p);
                }
                case 3 -> {
                    if (normalQueue.isEmpty()) {
                        System.out.println("Queue is empty. No patient to discharge.");
                    } else {
                        NormalPatient removed = normalQueue.dequeue();
                        System.out.println("Discharged: " + removed);
                    }
                }
                case 4 -> {
                    boolean ok = normalQueue.saveToFile(patientsPath);
                    System.out.println(ok ? "Saved successfully." : "Save failed (see error above)."
                    );
                }
                case 0 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void emergencyTriageMenu() {
        while (true) {
            System.out.println("\n----------------------------");
            System.out.println(" Emergency Triage (Priority)");
            System.out.println("----------------------------");
            System.out.println("Severity: 1=Critical (highest), 5=Stable (lowest)");
            System.out.println("1) View patients by priority");
            System.out.println("2) Add emergency patient");
            System.out.println("3) Treat highest priority patient");
            System.out.println("4) Save to file");
            System.out.println("0) Back");

            int choice = readInt("Choose an option: ", 0, 4);
            switch (choice) {
                case 1 -> {
                    System.out.println("\nCurrent Emergency Queue (Priority):");
                    emergencyQueue.print();
                }
                case 2 -> {
                    EmergencyPatient p = inputEmergencyPatient();
                    emergencyQueue.add(p);
                    System.out.println("Added: " + p);
                }
                case 3 -> {
                    if (emergencyQueue.isEmpty()) {
                        System.out.println("Emergency queue is empty. No patient to treat.");
                    } else {
                        EmergencyPatient treated = emergencyQueue.poll();
                        System.out.println("Treated (removed highest priority): " + treated);
                    }
                }
                case 4 -> {
                    boolean ok = emergencyQueue.saveToFile(emergencyPath);
                    System.out.println(ok ? "Saved successfully." : "Save failed (see error above)."
                    );
                }
                case 0 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void ambulanceDispatchMenu() {
        // If hospitals/graph couldn't load, still show menu but with warnings.
        if (hospitals.isEmpty()) {
            System.out.println("\n[Warning] No hospitals loaded. Please ensure hospitals.txt exists and is valid.");
        }

        while (true) {
            System.out.println("\n----------------------------");
            System.out.println(" Ambulance Dispatch (Graph)");
            System.out.println("----------------------------");
            System.out.println("1) Display hospitals and capacities");
            System.out.println("2) Show graph connections");
            System.out.println("3) Run Dijkstra (nearest hospital with capacity > 0)");
            System.out.println("4) Save hospitals (capacities) to file");
            System.out.println("0) Back");

            int choice = readInt("Choose an option: ", 0, 4);
            switch (choice) {
                case 1 -> printHospitals();
                case 2 -> graph.printConnections();
                case 3 -> runDijkstraFlow();
                case 4 -> {
                    boolean ok = saveHospitals(hospitalsPath);
                    System.out.println(ok ? "Saved successfully." : "Save failed (see error above)."
                    );
                }
                case 0 -> {
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void runDijkstraFlow() {
        if (hospitals.isEmpty()) {
            System.out.println("No hospitals available. Load hospitals.txt first.");
            return;
        }
        if (graph.isEmpty()) {
            System.out.println("Graph is empty. Load hospital-graph.txt first.");
            return;
        }

        printHospitals();
        int idx = readInt("Choose source hospital number: ", 1, hospitals.size());
        Hospital source = hospitals.get(idx - 1);

        Graph.PathResult result = graph.shortestPathToNearestAvailableHospital(source);
        if (result == null) {
            System.out.println("No reachable hospital with available capacity > 0 found from: " + source.getName());
            return;
        }

        System.out.println("\nNearest hospital with capacity > 0:");
        System.out.println("Destination: " + result.destination.getName());
        System.out.println("Total travel time: " + result.totalTime + " minutes");
        System.out.println("Path:");
        for (int i = 0; i < result.path.size(); i++) {
            System.out.print(result.path.get(i).getName());
            if (i < result.path.size() - 1) System.out.print(" -> ");
        }
        System.out.println();

        // Optional enhancement: reduce capacity by 1 when dispatched.
        if (result.destination.getAvailableCapacity() > 0) {
            String yn = readLine("Dispatch ambulance to this hospital and reduce its capacity by 1? (y/n): ").trim().toLowerCase(Locale.ROOT);
            if (yn.equals("y") || yn.equals("yes")) {
                result.destination.decreaseCapacity(1);
                System.out.println("Capacity updated: " + result.destination.getName() + " now has availableCapacity=" + result.destination.getAvailableCapacity());

                // Offer to persist the updated capacities.
                String save = readLine("Save updated hospital capacities to hospitals.txt now? (y/n): ").trim().toLowerCase(Locale.ROOT);
                if (save.equals("y") || save.equals("yes")) {
                    boolean ok = saveHospitals(hospitalsPath);
                    System.out.println(ok ? "Saved." : "Save failed.");
                }
            }
        }
    }

    // -------------------- INPUT HELPERS --------------------

    private NormalPatient inputNormalPatient() {
        String name = readNonEmptyLine("Enter patient name: ");
        int age = readInt("Enter age: ", 0, 130);
        char gender = readGender("Enter gender (M/F): ");
        double weight = readDouble("Enter weight (kg): ", 0.0, 500.0);
        return new NormalPatient(name, age, gender, weight);
    }

    private EmergencyPatient inputEmergencyPatient() {
        String name = readNonEmptyLine("Enter patient name: ");
        int age = readInt("Enter age: ", 0, 130);
        char gender = readGender("Enter gender (M/F): ");
        double weight = readDouble("Enter weight (kg): ", 0.0, 500.0);
        int severity = readInt("Enter severity (1=Critical .. 5=Stable): ", 1, 5);
        return new EmergencyPatient(name, age, gender, weight, severity);
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    private String readNonEmptyLine(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (s != null && !s.trim().isEmpty()) return s.trim();
            System.out.println("Input cannot be empty.");
        }
    }

    private int readInt(String prompt, int minInclusive, int maxInclusive) {
        while (true) {
            String s = readLine(prompt).trim();
            try {
                int v = Integer.parseInt(s);
                if (v < minInclusive || v > maxInclusive) {
                    System.out.println("Please enter a number between " + minInclusive + " and " + maxInclusive + ".");
                    continue;
                }
                return v;
            } catch (NumberFormatException e) {
                System.out.println("Invalid integer. Try again.");
            }
        }
    }

    private double readDouble(String prompt, double minInclusive, double maxInclusive) {
        while (true) {
            String s = readLine(prompt).trim();
            try {
                double v = Double.parseDouble(s);
                if (v < minInclusive || v > maxInclusive) {
                    System.out.println("Please enter a number between " + minInclusive + " and " + maxInclusive + ".");
                    continue;
                }
                return v;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Try again.");
            }
        }
    }

    private char readGender(String prompt) {
        while (true) {
            String s = readLine(prompt).trim().toUpperCase(Locale.ROOT);
            if (s.length() == 1 && (s.charAt(0) == 'M' || s.charAt(0) == 'F')) {
                return s.charAt(0);
            }
            System.out.println("Please enter M or F.");
        }
    }

    // -------------------- FILE I/O (Part A, B, C) --------------------

    private boolean loadHospitals(String path) {
        hospitals.clear();
        hospitalByName.clear();
        graph.clear();

        File f = new File(path);
        if (!f.exists()) {
            System.out.println("[Error] hospitals file not found: " + path);
            return false;
        }

        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = parseParts(line, 3, ParseMode.HOSPITAL);
                if (parts == null) {
                    System.out.println("[Warning] Skipping invalid hospitals.txt line " + lineNo + ": " + line);
                    continue;
                }
                String name = parts[0];
                String address = parts[1];
                int capacity;
                try {
                    capacity = Integer.parseInt(parts[2]);
                } catch (NumberFormatException e) {
                    System.out.println("[Warning] Invalid capacity at line " + lineNo + ": " + line);
                    continue;
                }

                Hospital h = new Hospital(name, address, capacity);
                hospitals.add(h);
                hospitalByName.put(h.getName(), h);
                graph.addHospital(h);
            }
            return true;
        } catch (IOException e) {
            System.out.println("[Error] Failed to read hospitals file: " + e.getMessage());
            return false;
        }
    }

    private boolean loadGraph(String path) {
        File f = new File(path);
        if (!f.exists()) {
            System.out.println("[Error] graph file not found: " + path);
            return false;
        }
        if (hospitals.isEmpty()) {
            System.out.println("[Error] Cannot load graph before hospitals. Load hospitals.txt first.");
            return false;
        }

        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = parseParts(line, 3, ParseMode.GRAPH);
                if (parts == null) {
                    System.out.println("[Warning] Skipping invalid hospital-graph.txt line " + lineNo + ": " + line);
                    continue;
                }

                String aName = parts[0];
                String bName = parts[1];
                double time;
                try {
                    time = Double.parseDouble(parts[2]);
                } catch (NumberFormatException e) {
                    System.out.println("[Warning] Invalid travel time at line " + lineNo + ": " + line);
                    continue;
                }

                Hospital a = hospitalByName.get(aName);
                Hospital b = hospitalByName.get(bName);
                if (a == null || b == null) {
                    System.out.println("[Warning] Unknown hospital name(s) in graph at line " + lineNo + ": " + line);
                    continue;
                }

                graph.addUndirectedEdge(a, b, time);
            }
            return true;
        } catch (IOException e) {
            System.out.println("[Error] Failed to read graph file: " + e.getMessage());
            return false;
        }
    }

    private boolean saveHospitals(String path) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(path), StandardCharsets.UTF_8))) {
            for (Hospital h : hospitals) {
                pw.println(h.toFileString());
            }
            return true;
        } catch (IOException e) {
            System.out.println("[Error] Failed to save hospitals file: " + e.getMessage());
            return false;
        }
    }

    private void printHospitals() {
        System.out.println("\nHospitals:");
        if (hospitals.isEmpty()) {
            System.out.println("(none)");
            return;
        }
        for (int i = 0; i < hospitals.size(); i++) {
            Hospital h = hospitals.get(i);
            System.out.printf(Locale.ROOT, "%2d) %s | %s | capacity=%d%n",
                    i + 1, h.getName(), h.getAddress(), h.getAvailableCapacity());
        }
    }

    // -------------------- Robust parsing helpers --------------------

    private enum ParseMode { PATIENT_NORMAL, PATIENT_EMERGENCY, HOSPITAL, GRAPH }

    /**
     * Parses one line into a fixed number of fields.
     * Supports both comma-separated and whitespace-separated lines.
     */
    private static String[] parseParts(String line, int expectedFields, ParseMode mode) {
        if (line == null) return null;
        line = line.trim();
        if (line.isEmpty()) return null;

        // Prefer comma separated if present.
        if (line.contains(",")) {
            String[] raw = line.split(",");
            if (raw.length != expectedFields) return null;
            String[] out = new String[expectedFields];
            for (int i = 0; i < expectedFields; i++) out[i] = raw[i].trim();
            return out;
        }

        // Whitespace separated. Some fields (name/address) may contain spaces.
        String[] tokens = line.split("\\s+");
        if (tokens.length < expectedFields) return null;

        switch (mode) {
            case PATIENT_NORMAL -> {
                // Expected: name, age, gender, weight (name may have spaces)
                if (tokens.length < 4) return null;
                String weight = tokens[tokens.length - 1];
                String gender = tokens[tokens.length - 2];
                String age = tokens[tokens.length - 3];
                String name = join(tokens, 0, tokens.length - 4);
                return new String[]{name, age, gender, weight};
            }
            case PATIENT_EMERGENCY -> {
                // Expected: name, age, gender, weight, severity (name may have spaces)
                if (tokens.length < 5) return null;
                String severity = tokens[tokens.length - 1];
                String weight = tokens[tokens.length - 2];
                String gender = tokens[tokens.length - 3];
                String age = tokens[tokens.length - 4];
                String name = join(tokens, 0, tokens.length - 5);
                return new String[]{name, age, gender, weight, severity};
            }
            case HOSPITAL -> {
                // Expected: name, address, capacity (address may contain spaces; name assumed single token if whitespace format)
                if (tokens.length < 3) return null;
                String capacity = tokens[tokens.length - 1];
                String name = tokens[0];
                String address = join(tokens, 1, tokens.length - 2);
                return new String[]{name, address, capacity};
            }
            case GRAPH -> {
                // Expected: hospitalA, hospitalB, time (names assumed single token if whitespace format)
                if (tokens.length != 3) return null;
                return new String[]{tokens[0], tokens[1], tokens[2]};
            }
            default -> {
                return null;
            }
        }
    }

    private static String join(String[] tokens, int startInclusive, int endInclusive) {
        if (startInclusive > endInclusive) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = startInclusive; i <= endInclusive; i++) {
            if (i > startInclusive) sb.append(' ');
            sb.append(tokens[i]);
        }
        return sb.toString().trim();
    }
}

// ============================================================================
// PART A & B: Custom Linked List + Queue + Priority Queue
// ============================================================================

/**
 * Custom generic singly-linked list.
 * IMPORTANT: This is implemented from scratch and is used for Part A & B.
 */
class CustomLinkedList<T> {

    static class Node<T> {
        T data;
        Node<T> next;
        Node(T data) { this.data = data; }
    }

    // Custom visitor (no java.util.Iterator needed)
    interface Visitor<T> {
        void visit(T item, int index);
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    /** Adds to the end (default add behavior). */
    public void add(T data) { addLast(data); }

    public void addLast(T data) {
        if (data == null) throw new IllegalArgumentException("data cannot be null");
        Node<T> n = new Node<>(data);
        if (head == null) {
            head = tail = n;
        } else {
            tail.next = n;
            tail = n;
        }
        size++;
    }

    public void addFirst(T data) {
        if (data == null) throw new IllegalArgumentException("data cannot be null");
        Node<T> n = new Node<>(data);
        n.next = head;
        head = n;
        if (tail == null) tail = n;
        size++;
    }

    /**
     * Removes from the front (default remove behavior).
     */
    public T remove() { return removeFirst(); }

    public T removeFirst() {
        if (head == null) throw new NoSuchElementException("List is empty");
        T data = head.data;
        head = head.next;
        size--;
        if (head == null) tail = null;
        return data;
    }

    /** Returns front element without removing. */
    public T peek() { return peekFirst(); }

    public T peekFirst() {
        if (head == null) throw new NoSuchElementException("List is empty");
        return head.data;
    }

    public boolean isEmpty() { return size == 0; }

    public int size() { return size; }

    public void clear() {
        head = tail = null;
        size = 0;
    }

    /**
     * Insert while keeping the list sorted according to comparator.
     * This is used for the emergency priority queue (Part B).
     *
     * Stable ordering: if comparator returns 0 (equal priority), the new item is inserted AFTER
     * existing items with equal priority.
     */
    public void addSorted(T data, Comparator<T> comparator) {
        if (data == null) throw new IllegalArgumentException("data cannot be null");
        if (comparator == null) throw new IllegalArgumentException("comparator cannot be null");

        Node<T> newNode = new Node<>(data);

        if (head == null) {
            head = tail = newNode;
            size++;
            return;
        }

        // Insert before head if new data has higher priority (i.e., comparator says it's smaller)
        if (comparator.compare(data, head.data) < 0) {
            newNode.next = head;
            head = newNode;
            size++;
            return;
        }

        // Walk until the next node is greater than new data. Use >= 0 to keep stability.
        Node<T> prev = head;
        Node<T> cur = head.next;
        while (cur != null && comparator.compare(data, cur.data) >= 0) {
            prev = cur;
            cur = cur.next;
        }

        prev.next = newNode;
        newNode.next = cur;
        if (cur == null) tail = newNode;
        size++;
    }

    public void forEach(Visitor<T> visitor) {
        if (visitor == null) throw new IllegalArgumentException("visitor cannot be null");
        Node<T> cur = head;
        int i = 0;
        while (cur != null) {
            visitor.visit(cur.data, i);
            i++;
            cur = cur.next;
        }
    }
}

class Patient {
    private final String name;
    private final int age;
    private final char gender; // M/F
    private final double weight;

    public Patient(String name, int age, char gender, double weight) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("name cannot be empty");
        this.name = name.trim();
        this.age = age;
        this.gender = Character.toUpperCase(gender);
        this.weight = weight;
    }

    public String getName() { return name; }
    public int getAge() { return age; }
    public char getGender() { return gender; }
    public double getWeight() { return weight; }

    public String toFileString() {
        // Comma-separated to match provided sample files.
        return name + "," + age + "," + gender + "," + weight;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (age=%d, gender=%c, weight=%.1fkg)", name, age, gender, weight);
    }
}

class NormalPatient extends Patient {
    public NormalPatient(String name, int age, char gender, double weight) {
        super(name, age, gender, weight);
    }
}

class EmergencyPatient extends Patient {
    private final int severity; // 1..5

    public EmergencyPatient(String name, int age, char gender, double weight, int severity) {
        super(name, age, gender, weight);
        if (severity < 1 || severity > 5) throw new IllegalArgumentException("severity must be 1..5");
        this.severity = severity;
    }

    public int getSeverity() { return severity; }

    @Override
    public String toFileString() {
        return super.toFileString() + "," + severity;
    }

    @Override
    public String toString() {
        return super.toString() + " | severity=" + severity;
    }
}

/**
 * Part A: FIFO queue for normal admissions.
 * Must use CustomLinkedList (no built-in queue structures).
 */
class QueueNormal {
    private final CustomLinkedList<NormalPatient> list = new CustomLinkedList<>();

    public void enqueue(NormalPatient p) { list.addLast(p); }

    public NormalPatient dequeue() { return list.removeFirst(); }

    public NormalPatient peek() { return list.peekFirst(); }

    public boolean isEmpty() { return list.isEmpty(); }

    public int size() { return list.size(); }

    public void print() {
        if (list.isEmpty()) {
            System.out.println("(empty)");
            return;
        }
        list.forEach((p, idx) -> System.out.printf(Locale.ROOT, "%2d) %s%n", idx + 1, p));
    }

    public boolean loadFromFile(String path) {
        File f = new File(path);
        if (!f.exists()) {
            System.out.println("[Error] patients file not found: " + path);
            return false;
        }

        list.clear();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                // Accept comma-separated OR whitespace separated (with name possibly having spaces).
                String[] parts = parsePatientParts(line, false);
                if (parts == null) {
                    System.out.println("[Warning] Skipping invalid patients.txt line " + lineNo + ": " + line);
                    continue;
                }

                String name = parts[0];
                int age;
                char gender;
                double weight;
                try {
                    age = Integer.parseInt(parts[1]);
                    gender = parts[2].trim().toUpperCase(Locale.ROOT).charAt(0);
                    weight = Double.parseDouble(parts[3]);
                } catch (Exception e) {
                    System.out.println("[Warning] Skipping invalid patients.txt line " + lineNo + ": " + line);
                    continue;
                }

                enqueue(new NormalPatient(name, age, gender, weight));
            }
            return true;
        } catch (IOException e) {
            System.out.println("[Error] Failed to read patients file: " + e.getMessage());
            return false;
        }
    }

    public boolean saveToFile(String path) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(path), StandardCharsets.UTF_8))) {
            list.forEach((p, idx) -> pw.println(p.toFileString()));
            return true;
        } catch (IOException e) {
            System.out.println("[Error] Failed to save patients file: " + e.getMessage());
            return false;
        }
    }

    /* Package-private so PriorityQueueEmergency can reuse robust parsing. */
    static String[] parsePatientParts(String line, boolean emergency) {
        line = line.trim();
        if (line.isEmpty()) return null;
        if (line.contains(",")) {
            String[] raw = line.split(",");
            if ((!emergency && raw.length != 4) || (emergency && raw.length != 5)) return null;
            String[] out = new String[raw.length];
            for (int i = 0; i < raw.length; i++) out[i] = raw[i].trim();
            return out;
        }

        // whitespace. If name has spaces, join tokens at beginning.
        String[] tokens = line.split("\\s+");
        if (!emergency) {
            if (tokens.length < 4) return null;
            String weight = tokens[tokens.length - 1];
            String gender = tokens[tokens.length - 2];
            String age = tokens[tokens.length - 3];
            String name = joinTokens(tokens, 0, tokens.length - 4);
            return new String[]{name, age, gender, weight};
        } else {
            if (tokens.length < 5) return null;
            String severity = tokens[tokens.length - 1];
            String weight = tokens[tokens.length - 2];
            String gender = tokens[tokens.length - 3];
            String age = tokens[tokens.length - 4];
            String name = joinTokens(tokens, 0, tokens.length - 5);
            return new String[]{name, age, gender, weight, severity};
        }
    }

    private static String joinTokens(String[] tokens, int startInclusive, int endInclusive) {
        if (startInclusive > endInclusive) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = startInclusive; i <= endInclusive; i++) {
            if (i > startInclusive) sb.append(' ');
            sb.append(tokens[i]);
        }
        return sb.toString().trim();
    }
}

/**
 * Part B: Priority queue for emergency triage.
 * Highest priority is LOWEST severity number (1 is highest priority).
 * Must use CustomLinkedList (no built-in PriorityQueue for Part B).
 */
class PriorityQueueEmergency {
    private final CustomLinkedList<EmergencyPatient> list = new CustomLinkedList<>();

    private static final Comparator<EmergencyPatient> SEVERITY_COMPARATOR = (a, b) -> {
        int cmp = Integer.compare(a.getSeverity(), b.getSeverity());
        if (cmp != 0) return cmp;
        // stable insertion is handled by CustomLinkedList.addSorted using >=
        return 0;
    };

    public void add(EmergencyPatient p) {
        list.addSorted(p, SEVERITY_COMPARATOR);
    }

    /** Remove highest priority (lowest severity). */
    public EmergencyPatient poll() {
        return list.removeFirst();
    }

    public EmergencyPatient peek() {
        return list.peekFirst();
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }

    public int size() {
        return list.size();
    }

    public void print() {
        if (list.isEmpty()) {
            System.out.println("(empty)");
            return;
        }
        list.forEach((p, idx) -> System.out.printf(Locale.ROOT, "%2d) %s%n", idx + 1, p));
    }

    public boolean loadFromFile(String path) {
        File f = new File(path);
        if (!f.exists()) {
            System.out.println("[Error] emergency patients file not found: " + path);
            return false;
        }

        list.clear();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = QueueNormal.parsePatientParts(line, true);
                if (parts == null) {
                    System.out.println("[Warning] Skipping invalid patients-emergency.txt line " + lineNo + ": " + line);
                    continue;
                }

                String name = parts[0];
                int age;
                char gender;
                double weight;
                int severity;
                try {
                    age = Integer.parseInt(parts[1]);
                    gender = parts[2].trim().toUpperCase(Locale.ROOT).charAt(0);
                    weight = Double.parseDouble(parts[3]);
                    severity = Integer.parseInt(parts[4]);
                } catch (Exception e) {
                    System.out.println("[Warning] Skipping invalid patients-emergency.txt line " + lineNo + ": " + line);
                    continue;
                }

                add(new EmergencyPatient(name, age, gender, weight, severity));
            }
            return true;
        } catch (IOException e) {
            System.out.println("[Error] Failed to read emergency patients file: " + e.getMessage());
            return false;
        }
    }

    public boolean saveToFile(String path) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(path), StandardCharsets.UTF_8))) {
            list.forEach((p, idx) -> pw.println(p.toFileString()));
            return true;
        } catch (IOException e) {
            System.out.println("[Error] Failed to save emergency patients file: " + e.getMessage());
            return false;
        }
    }
}

// ============================================================================
// PART C: Hospital + Graph + Dijkstra (built-in Map/List/PriorityQueue allowed)
// ============================================================================

class Hospital {
    private final String name;
    private final String address;
    private int availableCapacity;

    public Hospital(String name, String address, int availableCapacity) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("hospital name cannot be empty");
        if (address == null) address = "";
        this.name = name.trim();
        this.address = address.trim();
        this.availableCapacity = availableCapacity;
    }

    public String getName() { return name; }
    public String getAddress() { return address; }
    public int getAvailableCapacity() { return availableCapacity; }

    public void decreaseCapacity(int amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must be >= 0");
        availableCapacity = Math.max(0, availableCapacity - amount);
    }

    public String toFileString() {
        return name + "," + address + "," + availableCapacity;
    }

    @Override
    public String toString() {
        return name + " (" + address + ", capacity=" + availableCapacity + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Hospital)) return false;
        Hospital hospital = (Hospital) o;
        return name.equalsIgnoreCase(hospital.name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase(Locale.ROOT).hashCode();
    }
}

class Graph {

    static class Edge {
        final Hospital to;
        final double time;
        Edge(Hospital to, double time) {
            this.to = to;
            this.time = time;
        }
    }

    private final Map<Hospital, List<Edge>> adj = new HashMap<>();

    public void clear() { adj.clear(); }

    public boolean isEmpty() { return adj.isEmpty(); }

    public void addHospital(Hospital h) {
        adj.computeIfAbsent(h, k -> new ArrayList<>());
    }

    public void addUndirectedEdge(Hospital a, Hospital b, double time) {
        addHospital(a);
        addHospital(b);
        adj.get(a).add(new Edge(b, time));
        adj.get(b).add(new Edge(a, time));
    }

    public void printConnections() {
        if (adj.isEmpty()) {
            System.out.println("(graph is empty)");
            return;
        }

        System.out.println("\nGraph connections (undirected edges):");
        Set<String> printed = new HashSet<>();

        for (Map.Entry<Hospital, List<Edge>> entry : adj.entrySet()) {
            Hospital from = entry.getKey();
            for (Edge e : entry.getValue()) {
                String a = from.getName();
                String b = e.to.getName();
                String key = a.compareToIgnoreCase(b) <= 0 ? (a + "|" + b) : (b + "|" + a);
                if (printed.add(key)) {
                    System.out.printf(Locale.ROOT, "- %s <-> %s : %.1f min%n", a, b, e.time);
                }
            }
        }
    }

    /**
     * Dijkstra's algorithm to find the shortest path from source hospital
     * to the nearest hospital that has availableCapacity > 0.
     *
     * - Uses Java's built-in PriorityQueue here (allowed for Part C).
     * - Graph edges are undirected and travel time is the weight.
     */
    public PathResult shortestPathToNearestAvailableHospital(Hospital source) {
        if (source == null) throw new IllegalArgumentException("source cannot be null");
        if (!adj.containsKey(source)) return null;

        // distance and predecessor maps
        Map<Hospital, Double> dist = new HashMap<>();
        Map<Hospital, Hospital> prev = new HashMap<>();

        for (Hospital h : adj.keySet()) {
            dist.put(h, Double.POSITIVE_INFINITY);
            prev.put(h, null);
        }
        dist.put(source, 0.0);

        class NodeDist {
            final Hospital h;
            final double d;
            NodeDist(Hospital h, double d) { this.h = h; this.d = d; }
        }

        PriorityQueue<NodeDist> pq = new PriorityQueue<>(Comparator.comparingDouble(n -> n.d));
        pq.add(new NodeDist(source, 0.0));

        while (!pq.isEmpty()) {
            NodeDist cur = pq.poll();
            if (cur.d > dist.get(cur.h)) continue; // outdated entry

            for (Edge e : adj.getOrDefault(cur.h, Collections.emptyList())) {
                double nd = cur.d + e.time;
                if (nd < dist.get(e.to)) {
                    dist.put(e.to, nd);
                    prev.put(e.to, cur.h);
                    pq.add(new NodeDist(e.to, nd));
                }
            }
        }

        // Find nearest hospital with availableCapacity > 0
        Hospital best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (Map.Entry<Hospital, Double> entry : dist.entrySet()) {
            Hospital h = entry.getKey();
            double d = entry.getValue();
            if (d == Double.POSITIVE_INFINITY) continue;
            if (h.getAvailableCapacity() <= 0) continue;
            if (d < bestDist) {
                bestDist = d;
                best = h;
            }
        }

        if (best == null) return null;

        // Reconstruct path from source to best using prev map.
        List<Hospital> path = new ArrayList<>();
        Hospital step = best;
        while (step != null) {
            path.add(step);
            step = prev.get(step);
        }
        Collections.reverse(path);

        return new PathResult(best, bestDist, path);
    }

    static class PathResult {
        final Hospital destination;
        final double totalTime;
        final List<Hospital> path;
        PathResult(Hospital destination, double totalTime, List<Hospital> path) {
            this.destination = destination;
            this.totalTime = totalTime;
            this.path = path;
        }
    }
}
