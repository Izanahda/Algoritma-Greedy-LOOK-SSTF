import java.util.*;

// timePerFloor = 2s, doorTime = 7s (hanya dihitung saat ada naik/atau turun, sekali per lantai)

public class ElevatorSimulation {

    static class Request {
        int id;
        int requestTime;
        int source;
        int destination;
        boolean activated = false;
        boolean picked = false;
        boolean completed = false;

        Request(int id, int requestTime, int source, int destination) {
            this.id = id;
            this.requestTime = requestTime;
            this.source = source;
            this.destination = destination;
        }
    }

    public static void main(String[] args) {
        // Parameter simulasi
        final int timePerFloor = 2; // detik per lantai
        final int doorTime = 7; // detik, buka&tutup sekali jika ada event (naik/atau turun)
        final int startFloor = 1;

        // Dataset
        List<Request> requests = Arrays.asList(
                new Request(1, 1, 2, 7),
                new Request(2, 2, 1, 3),
                new Request(3, 2, 4, 1),
                new Request(4, 3, 3, 6),
                new Request(5, 5, 5, 2),
                new Request(6, 7, 4, 9),
                new Request(7, 7, 8, 6));

        // Urutkan request berdasarkan waktu
        requests.sort(Comparator.comparingInt(r -> r.requestTime));

        int currentTime = 0;
        int currentFloor = startFloor;
        String direction = "UP"; // awal: naik
        List<Integer> stopSequence = new ArrayList<>(); // catat urutan lantai elevator berhenti/rute

        System.out.println("===== SIMULASI ELEVATOR (Greedy Directional LOOK-SSTF) =====");
        System.out.println(
                "Start floor: " + startFloor + ", timePerFloor: " + timePerFloor + "s, doorTime: " + doorTime + "s");
        System.out.println();

        // Loop sampai semua request completed
        while (true) {
            // 1) Aktifkan request yang waktunya sudah tiba
            for (Request r : requests) {
                if (!r.activated && r.requestTime <= currentTime) {
                    r.activated = true;
                    System.out.println("[" + r.requestTime + "s] Request " + r.id + " aktif (asal " + r.source
                            + " --> tujuan " + r.destination + ")");
                }
            }

            // 2) Jika semua selesai => break
            boolean allDone = true;
            for (Request r : requests) {
                if (!r.completed) {
                    allDone = false;
                    break;
                }
            }
            if (allDone)
                break;

            // 3) Lantai yang harus dikunjungi pickup + dropoff
            Set<Integer> pendingFloors = new HashSet<>();
            for (Request r : requests) {
                if (r.activated && !r.picked)
                    pendingFloors.add(r.source);
                if (r.picked && !r.completed)
                    pendingFloors.add(r.destination);
            }

            // 4) Jika tidak ada pending/wait req -> fast-forward/wait
            if (pendingFloors.isEmpty()) {
                // cari next request time
                int nextTime = Integer.MAX_VALUE;
                for (Request r : requests) {
                    if (!r.activated && r.requestTime < nextTime)
                        nextTime = r.requestTime;
                }
                if (nextTime == Integer.MAX_VALUE) {
                    break;
                } else {
                    // loncat ke waktu berikutnya supaya req aktif
                    currentTime = nextTime;
                    continue;
                }
            }

            // 5) LOOK: ambil req hanya pada arah saat ini
            List<Integer> candidates = new ArrayList<>();
            for (Integer f : pendingFloors) {
                if (direction.equals("UP") && f >= currentFloor)
                    candidates.add(f);
                if (direction.equals("DOWN") && f <= currentFloor)
                    candidates.add(f);
            }

            // 6) Jika tidak ada req di arah saat ini -> balik arah lalu recompute
            // candidates
            if (candidates.isEmpty()) {
                direction = direction.equals("UP") ? "DOWN" : "UP";
                for (Integer f : pendingFloors) {
                    if (direction.equals("UP") && f >= currentFloor)
                        candidates.add(f);
                    if (direction.equals("DOWN") && f <= currentFloor)
                        candidates.add(f);
                }
            }

            // 7) SSTF di dalam candidates: pilih target floor dengan jarak minimum
            int nextFloor = currentFloor;
            int bestDist = Integer.MAX_VALUE;
            for (int f : candidates) {
                int d = Math.abs(f - currentFloor);
                if (d < bestDist) {
                    bestDist = d;
                    nextFloor = f;
                }
            }

            // 8) Gerak ke nextFloor (jika sama lantai, travel 0)
            int travelTime = Math.abs(nextFloor - currentFloor) * timePerFloor;
            currentTime += travelTime;
            System.out.print(
                    "[" + currentTime + "s] Elevator bergerak dari lantai " + currentFloor + " ke lantai " + nextFloor);

            List<Request> dropList = new ArrayList<>();
            List<Request> pickList = new ArrayList<>();
            for (Request r : requests) {
                if (r.picked && !r.completed && r.destination == nextFloor)
                    dropList.add(r);
                if (r.activated && !r.picked && r.source == nextFloor)
                    pickList.add(r);
            }

            StringBuilder note = new StringBuilder();
            if (!dropList.isEmpty()) {
                note.append(" (mengantar request");
                boolean first = true;
                for (Request r : dropList) {
                    if (!first)
                        note.append(",");
                    note.append(" " + r.id);
                    first = false;
                }
                note.append(")");
            }
            if (!pickList.isEmpty()) {
                if (note.length() == 0)
                    note.append(" (mengambil request");
                else
                    note.append(" (mengambil request");
                boolean first = true;
                for (Request r : pickList) {
                    if (!first)
                        note.append(",");
                    note.append(" " + r.id + "(--> " + r.destination + ")");
                    first = false;
                }
                note.append(")");
            }
            System.out.println(note.toString());

            // update currentFloor
            currentFloor = nextFloor;
            if (stopSequence.isEmpty() || stopSequence.get(stopSequence.size() - 1) != currentFloor) {
                stopSequence.add(currentFloor);
            }

            // 9) Jika ada drop/pick -> doorTime sekali saja
            if (!dropList.isEmpty() || !pickList.isEmpty()) {
                // tambahkan doorTime (sekali)
                currentTime += doorTime;

                // drop first
                for (Request r : dropList) {
                    r.completed = true;
                    r.picked = true;
                    System.out.println(
                            "[" + currentTime + "s] Penumpang request " + r.id + " turun di lantai " + currentFloor);
                }
                // then pickups
                for (Request r : pickList) {
                    r.picked = true;
                    System.out.println("[" + currentTime + "s] Penumpang request " + r.id + " naik (tujuan "
                            + r.destination + ")");
                }
            }

            // loop kembali
        } // end while

        System.out.println();
        System.out.println("===== RUTE LANTAI YANG DIKUNJUNGI ELEVATOR (URUTAN) =====");
        for (int f : stopSequence)
            System.out.print(f + " ");
        System.out.println();

        System.out.println();
        System.out.println("===== SIMULASI SELESAI =====");
        System.out.println("TOTAL WAKTU: " + currentTime + " detik");
    }
}
