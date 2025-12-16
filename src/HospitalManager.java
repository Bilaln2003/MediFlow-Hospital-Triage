import java.util.*;

// ---------------- PATIENT ----------------
class Patient implements Comparable<Patient> {
    String id, name, condition;
    int severity;

    Patient(String id, String name, String condition, int severity) {
        this.id = id;
        this.name = name;
        this.condition = condition;
        this.severity = severity;
    }

    // Higher severity treated first
    public int compareTo(Patient p) {
        return p.severity - this.severity;
    }
}

// ---------------- DOCTOR ----------------
class Doctor {
    String name, specialty;
    boolean isBusy = false;

    Doctor(String name, String specialty) {
        this.name = name;
        this.specialty = specialty;
    }
}

// ---------------- HOSPITAL MANAGER ----------------
public class HospitalManager {

    // Names required by Main.java
    public ArrayList<Doctor> traumaTeam = new ArrayList<>();
    public ArrayList<Doctor> generalTeam = new ArrayList<>();

    public PriorityQueue<Patient> emergencyQueue = new PriorityQueue<>();
    public LinkedList<Patient> normalQueue = new LinkedList<>();

    private HashMap<String, Patient> allRecords = new HashMap<>();
    private Stack<String> logs = new Stack<>();

    private int idCounter = 1;

    // ---------------- SETUP ----------------
    public HospitalManager() {
        traumaTeam.add(new Doctor("Sara", "Neurosurgeon"));
        traumaTeam.add(new Doctor("Akber", "Cardiologist"));
        traumaTeam.add(new Doctor("Imran", "Trauma Surgeon"));

        generalTeam.add(new Doctor("Saleem", "General Physician"));
        generalTeam.add(new Doctor("Qasim", "Diagnostician"));
    }

    // ---------------- ADD PATIENT ----------------
    public void addPatient(String name, String condition, int severity) {
        String id = String.valueOf(idCounter++);
        Patient p = new Patient(id, name, condition, severity);

        allRecords.put(id, p);

        if (severity >= 7) {
            emergencyQueue.add(p);
            logs.push("ADD_EMERGENCY|" + id);
        } else {
            normalQueue.add(p);
            logs.push("ADD_NORMAL|" + id);
        }
    }

    // ---------------- TREAT PATIENT ----------------
    public String treatNextPatient() {

        // Emergency patients first
        if (!emergencyQueue.isEmpty()) {

            List<Patient> skipped = new ArrayList<>();
            Patient chosen = null;
            Doctor doctor = null;

            while (!emergencyQueue.isEmpty()) {
                Patient current = emergencyQueue.poll();
                Doctor d = findAvailableDoctor(current, traumaTeam);

                if (d != null) {
                    chosen = current;
                    doctor = d;
                    break;
                }
                skipped.add(current);
            }

            emergencyQueue.addAll(skipped);

            if (chosen != null) {
                doctor.isBusy = true;
                logs.push("TREATED|" + doctor.name);
                return "🚨 Dr. " + doctor.name + " treating " + chosen.name;
            }
        }

        // Normal patients (FIFO)
        if (!normalQueue.isEmpty()) {
            Patient p = normalQueue.peek();
            Doctor d = findAvailableDoctor(p, generalTeam);

            if (d != null) {
                normalQueue.poll();
                d.isBusy = true;
                logs.push("TREATED|" + d.name);
                return "✅ Dr. " + d.name + " treating " + p.name;
            }
        }

        if (!emergencyQueue.isEmpty() || !normalQueue.isEmpty())
            return "⏳ Waiting: Doctors are busy.";

        return "No patients waiting.";
    }

    // ---------------- DISCHARGE ----------------
    public List<String> getBusyDoctors() {
        List<String> list = new ArrayList<>();
        for (Doctor d : traumaTeam) if (d.isBusy) list.add(d.name);
        for (Doctor d : generalTeam) if (d.isBusy) list.add(d.name);
        return list;
    }

    public void dischargeSpecificDoctor(String name) {
        freeDoctor(name);
    }

    // ---------------- UNDO ----------------
    public String undoLastAction() {
        if (logs.isEmpty()) return "Nothing to undo";

        String[] parts = logs.pop().split("\\|");

        if (parts[0].equals("ADD_EMERGENCY")) {
            emergencyQueue.remove(allRecords.remove(parts[1]));
            return "Undo: Emergency admission removed.";
        }
        if (parts[0].equals("ADD_NORMAL")) {
            normalQueue.remove(allRecords.remove(parts[1]));
            return "Undo: Normal admission removed.";
        }
        if (parts[0].equals("TREATED")) {
            freeDoctor(parts[1]);
            return "Undo: Treatment cancelled.";
        }

        return "Undo done.";
    }

    // ---------------- HELPERS ----------------
    private void freeDoctor(String name) {
        for (Doctor d : traumaTeam)
            if (d.name.equals(name)) d.isBusy = false;

        for (Doctor d : generalTeam)
            if (d.name.equals(name)) d.isBusy = false;
    }

    // ORIGINAL matching logic preserved
    private Doctor findAvailableDoctor(Patient p, ArrayList<Doctor> team) {
        String c = p.condition.toLowerCase();
        String need = "Trauma Surgeon";

        if (c.contains("heart") || c.contains("cardio")) need = "Cardiologist";
        else if (c.contains("brain") || c.contains("head")) need = "Neurosurgeon";
        else if (team == generalTeam) need = "General";

        for (Doctor d : team) {
            boolean match = (team == generalTeam) || d.specialty.equals(need);
            if (match && !d.isBusy) return d;
        }
        return null;
    }
}
