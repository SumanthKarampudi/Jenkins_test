package com.example.tasks;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.stream.Collectors;

@WebServlet("/api/tasks")
public class TaskServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final transient TaskStore store = new TaskStore();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(store.all().stream().map(TaskServlet::toJson)
                .collect(Collectors.joining(",", "[", "]")));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (!trusted(req, res)) {
            return;
        }
        try {
            req.setCharacterEncoding("UTF-8");
            store.add(req.getParameter("title"));
            res.setStatus(HttpServletResponse.SC_CREATED);
        } catch (IllegalArgumentException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse res) throws IOException {
        change(req, res, false);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws IOException {
        change(req, res, true);
    }

    private void change(HttpServletRequest req, HttpServletResponse res, boolean remove) throws IOException {
        if (!trusted(req, res)) {
            return;
        }
        try {
            long id = Long.parseLong(req.getParameter("id"));
            boolean found = remove ? store.delete(id) : store.toggle(id);
            res.setStatus(found ? HttpServletResponse.SC_NO_CONTENT : HttpServletResponse.SC_NOT_FOUND);
        } catch (NumberFormatException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid id");
        }
    }

    /** Other websites cannot send this custom header without CORS approval (CSRF guard). */
    private boolean trusted(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if ("taskboard".equals(req.getHeader("X-Requested-With"))) {
            return true;
        }
        res.sendError(HttpServletResponse.SC_FORBIDDEN);
        return false;
    }

    static String toJson(Task t) {
        return "{\"id\":" + t.id() + ",\"title\":\"" + escape(t.title()) + "\",\"done\":" + t.done() + "}";
    }

    static String escape(String s) {
        StringBuilder out = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c < 0x20) {
                out.append(String.format("\\u%04x", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
