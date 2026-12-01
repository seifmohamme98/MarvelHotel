package com.marvelhotel.api;

import com.marvelhotel.exceptions.AuthException;
import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.model.Booking;
import com.marvelhotel.model.Hero;
import com.marvelhotel.model.Room;
import com.marvelhotel.model.RoomType;
import com.marvelhotel.model.User;
import com.marvelhotel.service.AuthService;
import com.marvelhotel.service.BookingService;
import com.marvelhotel.service.HotelService;
import com.marvelhotel.util.Json;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A small REST API around the same services the console uses, built on the
 * JDK's own HTTP server (no frameworks). This is what the Postman collection
 * in postman/ talks to.
 *
 * Endpoints:
 *   GET    /api/health
 *   GET    /api/rooms[?type=Suite&guests=2&checkIn=YYYY-MM-DD&checkOut=YYYY-MM-DD]
 *   GET    /api/rooms/{id}
 *   POST   /api/auth/register   {name, email, password}
 *   POST   /api/auth/login      {email, password}           -> {token, user}
 *   GET    /api/bookings        header X-Auth-Token
 *   POST   /api/bookings        header X-Auth-Token {roomId, checkIn, checkOut, guests}
 *   DELETE /api/bookings/{id}   header X-Auth-Token
 *   POST   /api/rooms           admin token {name, type, price, capacity, hero}
 *   PATCH  /api/rooms/{id}      admin token {price?, available?}
 */
public class ApiServer {

    private final HotelService hotelService;
    private final AuthService authService;
    private final BookingService bookingService;
    private final Map<String, String> tokenToEmail = new ConcurrentHashMap<>();
    private final int port;
    private final java.nio.file.Path webRoot; // static site to serve, or null

    public ApiServer(int port, HotelService hotelService,
                     AuthService authService, BookingService bookingService) {
        this(port, hotelService, authService, bookingService, null);
    }

    public ApiServer(int port, HotelService hotelService,
                     AuthService authService, BookingService bookingService,
                     java.nio.file.Path webRoot) {
        this.port = port;
        this.hotelService = hotelService;
        this.authService = authService;
        this.bookingService = bookingService;
        this.webRoot = webRoot;
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", this::route);
        if (webRoot != null && java.nio.file.Files.isDirectory(webRoot)) {
            server.createContext("/", this::serveStatic);
            System.out.println("Marvel Hotel site on http://localhost:" + port + "/  (from " + webRoot + ")");
        }
        server.start();
        System.out.println("Marvel Hotel API listening on http://localhost:" + port + "/api/health");
        System.out.println("Demo guest: guest@marvel.test / Hero123!   Demo admin: admin@marvel.test / Assemble123!");
    }

    /** Serves the static web site (index.html, app.js, styles.css, assets/...). */
    private void serveStatic(HttpExchange ex) throws IOException {
        try {
            if (!ex.getRequestMethod().equals("GET")) {
                send(ex, 405, Map.of("error", "Method not allowed."));
                return;
            }
            String path = ex.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }
            java.nio.file.Path file = webRoot.resolve(path.substring(1)).normalize();
            if (!file.startsWith(webRoot.normalize()) || !java.nio.file.Files.isRegularFile(file)) {
                send(ex, 404, Map.of("error", "Not found: " + path));
                return;
            }
            byte[] bytes = java.nio.file.Files.readAllBytes(file);
            ex.getResponseHeaders().set("Content-Type", contentType(file.toString()));
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        } finally {
            ex.close();
        }
    }

    private static String contentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "text/javascript; charset=utf-8";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }

    private void route(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            String path = ex.getRequestURI().getPath();
            Map<String, String> query = query(ex.getRequestURI().getRawQuery());

            if (method.equals("GET") && path.equals("/api/health")) {
                send(ex, 200, Map.of("status", "ok", "hotel", "Marvel Hotel"));
            } else if (method.equals("GET") && path.equals("/api/rooms")) {
                listRooms(ex, query);
            } else if (method.equals("GET") && path.matches("/api/rooms/[^/]+")) {
                getRoom(ex, path.substring("/api/rooms/".length()));
            } else if (method.equals("POST") && path.equals("/api/auth/register")) {
                register(ex);
            } else if (method.equals("POST") && path.equals("/api/auth/login")) {
                login(ex);
            } else if (method.equals("GET") && path.equals("/api/bookings")) {
                myBookings(ex);
            } else if (method.equals("POST") && path.equals("/api/bookings")) {
                createBooking(ex);
            } else if (method.equals("DELETE") && path.matches("/api/bookings/[^/]+")) {
                cancelBooking(ex, path.substring("/api/bookings/".length()));
            } else if (method.equals("POST") && path.equals("/api/rooms")) {
                addRoom(ex);
            } else if (method.equals("PATCH") && path.matches("/api/rooms/[^/]+")) {
                patchRoom(ex, path.substring("/api/rooms/".length()));
            } else {
                send(ex, 404, Map.of("error", "Unknown endpoint: " + method + " " + path));
            }
        } catch (AuthException e) {
            send(ex, 401, Map.of("error", e.getMessage()));
        } catch (HotelException e) {
            int status = e.getClass().getSimpleName().contains("NotFound") ? 404
                    : e.getClass().getSimpleName().equals("ForbiddenException") ? 403
                    : e.getClass().getSimpleName().equals("RoomNotAvailableException") ? 409
                    : 400;
            send(ex, status, Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            send(ex, 400, Map.of("error", "Bad request: " + e.getMessage()));
        } catch (Exception e) {
            send(ex, 500, Map.of("error", "Internal error: " + e.getMessage()));
        } finally {
            ex.close();
        }
    }

    // ---------- handlers ----------

    private void listRooms(HttpExchange ex, Map<String, String> query)
            throws IOException, HotelException {
        RoomType type = query.containsKey("type") ? RoomType.fromLabel(query.get("type")) : null;
        int guests = query.containsKey("guests") ? Integer.parseInt(query.get("guests")) : 0;
        List<Room> rooms;
        if (query.containsKey("checkIn") && query.containsKey("checkOut")) {
            rooms = bookingService.searchAvailableRooms(type,
                    LocalDate.parse(query.get("checkIn")),
                    LocalDate.parse(query.get("checkOut")), guests);
        } else {
            rooms = hotelService.search(type, guests);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Room r : rooms) {
            out.add(roomJson(r));
        }
        send(ex, 200, Map.of("count", out.size(), "rooms", out));
    }

    private void getRoom(HttpExchange ex, String id) throws IOException, HotelException {
        send(ex, 200, roomJson(hotelService.findRoom(id)));
    }

    private void register(HttpExchange ex) throws IOException, HotelException {
        Map<String, Object> body = Json.parseObject(readBody(ex));
        User user = authService.register(str(body, "name"), str(body, "email"), str(body, "password"));
        send(ex, 201, Map.of("message", "Account created. Welcome, true believer!",
                "user", userJson(user)));
    }

    private void login(HttpExchange ex) throws IOException, HotelException {
        Map<String, Object> body = Json.parseObject(readBody(ex));
        User user = authService.login(str(body, "email"), str(body, "password"));
        String token = UUID.randomUUID().toString();
        tokenToEmail.put(token, user.getEmail());
        send(ex, 200, Map.of("token", token, "user", userJson(user),
                "welcome", user.welcomeLine()));
    }

    private void myBookings(HttpExchange ex) throws IOException, HotelException {
        User user = requireUser(ex);
        // Admins see every booking (room control + export); guests see their own.
        List<Booking> visible = user.isAdmin()
                ? bookingService.allBookings() : bookingService.bookingsFor(user);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Booking b : visible) {
            out.add(bookingJson(b));
        }
        send(ex, 200, Map.of("count", out.size(), "bookings", out));
    }

    private void createBooking(HttpExchange ex) throws IOException, HotelException {
        User user = requireUser(ex);
        Map<String, Object> body = Json.parseObject(readBody(ex));
        int guests = body.get("guests") instanceof Number
                ? ((Number) body.get("guests")).intValue() : 1;
        Booking booking = bookingService.createBooking(user, str(body, "roomId"),
                LocalDate.parse(str(body, "checkIn")),
                LocalDate.parse(str(body, "checkOut")), guests);
        send(ex, 201, Map.of("message", "Booking confirmed!", "booking", bookingJson(booking)));
    }

    private void cancelBooking(HttpExchange ex, String id) throws IOException, HotelException {
        User user = requireUser(ex);
        Booking booking = bookingService.cancelBooking(user, id);
        send(ex, 200, Map.of("message", "Booking cancelled.", "booking", bookingJson(booking)));
    }

    private void addRoom(HttpExchange ex) throws IOException, HotelException {
        requireAdmin(ex);
        Map<String, Object> body = Json.parseObject(readBody(ex));
        Room room = hotelService.addRoom(str(body, "name"),
                RoomType.fromLabel(str(body, "type")),
                ((Number) body.get("price")).intValue(),
                ((Number) body.get("capacity")).intValue(),
                body.containsKey("hero") ? Hero.fromKey(str(body, "hero")) : Hero.CAPTAIN_AMERICA);
        send(ex, 201, Map.of("message", "Room added.", "room", roomJson(room)));
    }

    private void patchRoom(HttpExchange ex, String id) throws IOException, HotelException {
        requireAdmin(ex);
        Map<String, Object> body = Json.parseObject(readBody(ex));
        Room room = hotelService.findRoom(id);
        if (body.containsKey("price")) {
            room = hotelService.updatePrice(id, ((Number) body.get("price")).intValue());
        }
        if (body.containsKey("capacity")) {
            room = hotelService.setCapacity(id, ((Number) body.get("capacity")).intValue());
        }
        if (body.containsKey("available")) {
            room = hotelService.setAvailability(id, (Boolean) body.get("available"));
        }
        send(ex, 200, Map.of("message", "Room updated.", "room", roomJson(room)));
    }

    // ---------- helpers ----------

    private User requireUser(HttpExchange ex) throws AuthException {
        String token = ex.getRequestHeaders().getFirst("X-Auth-Token");
        String email = token == null ? null : tokenToEmail.get(token);
        User user = email == null ? null : authService.findByEmail(email);
        if (user == null) {
            throw new AuthException("Please sign in first (missing or bad X-Auth-Token).");
        }
        return user;
    }

    private User requireAdmin(HttpExchange ex) throws AuthException {
        User user = requireUser(ex);
        if (!user.isAdmin()) {
            throw new AuthException("Admin access required.");
        }
        return user;
    }

    static Map<String, Object> roomJson(Room r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("name", r.getName());
        m.put("type", r.getType().label());
        m.put("pricePerNight", r.getPricePerNight());
        m.put("capacity", r.getCapacity());
        m.put("available", r.isAvailable());
        m.put("hero", r.getHero().displayName());
        m.put("theme", r.getHero().key()); // matches the web site's asset names
        return m;
    }

    static Map<String, Object> userJson(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("name", u.getName());
        m.put("email", u.getEmail());
        m.put("role", u.role().name());
        return m;
    }

    static Map<String, Object> bookingJson(Booking b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("guestEmail", b.getGuestEmail());
        m.put("roomId", b.getRoomId());
        m.put("roomName", b.getRoomName());
        m.put("checkIn", b.getCheckIn().toString());
        m.put("checkOut", b.getCheckOut().toString());
        m.put("nights", b.nights());
        m.put("guests", b.getGuests());
        m.put("totalPrice", b.getTotalPrice());
        m.put("status", b.getStatus().name());
        return m;
    }

    private static String str(Map<String, Object> body, String key) {
        Object v = body.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private static Map<String, String> query(String raw) {
        Map<String, String> out = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                out.put(pair.substring(0, eq),
                        java.net.URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return out;
    }

    private static String readBody(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void send(HttpExchange ex, int status, Map<String, ?> body) throws IOException {
        byte[] bytes = Json.stringify(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
