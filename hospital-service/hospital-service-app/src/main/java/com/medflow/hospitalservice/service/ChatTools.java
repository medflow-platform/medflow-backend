package com.medflow.hospitalservice.service;

import java.util.List;
import java.util.Map;

public class ChatTools {

    public static List<Map<String, Object>> getAvailableTools() {
        return List.of(
                tool("analyze_assignments",
                        "Analyze hospital assignments to detect overloads, capacity issues, and inefficiencies.",
                        Map.of()),
                tool("fix_overload",
                        "Automatically resolve staff overloads by reassigning staff to rooms based on optimized logic.",
                        Map.of()),
                tool("get_all_staff", "List all staff members in the current hospital.", Map.of()),
                tool("get_all_doctors", "List all doctors in the current hospital.", Map.of()),
                tool("get_all_nurses", "List all nurses in the current hospital.", Map.of()),
                tool("get_staff_info",
                        "Retrieve detailed workload, performance, and risk insights for a specific staff member.",
                        Map.of(
                                "staffId",
                                Map.of("type", "string", "description",
                                        "The UUID of the staff member (use if a 36-character ID is provided)."),
                                "email",
                                Map.of("type", "string", "description", "The email address of the staff member."),
                                "firstName",
                                Map.of("type", "string", "description", "The first name of the staff member."),
                                "lastName",
                                Map.of("type", "string", "description", "The last name of the staff member."))),
                tool("get_room_issues",
                        "Identify specific rooms that exceed safe capacity limits or have assignment pressure.",
                        Map.of()));
    }

    private static Map<String, Object> tool(String name, String description, Map<String, Object> properties) {
        return Map.of(
                "type", "function",
                "function", Map.of(
                        "name", name,
                        "description", description,
                        "parameters", Map.of(
                                "type", "object",
                                "properties", properties)));
    }
}
