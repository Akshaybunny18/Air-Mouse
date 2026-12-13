package pcserver;

import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class ServerMain {
    
    private static final Map<String, Integer> SPECIAL_KEYS = new HashMap<>();
    
    static {
        // Initialize special key mappings
        SPECIAL_KEYS.put("enter", KeyEvent.VK_ENTER);
        SPECIAL_KEYS.put("escape", KeyEvent.VK_ESCAPE);
        SPECIAL_KEYS.put("esc", KeyEvent.VK_ESCAPE);
        SPECIAL_KEYS.put("backspace", KeyEvent.VK_BACK_SPACE);
        SPECIAL_KEYS.put("delete", KeyEvent.VK_DELETE);
        SPECIAL_KEYS.put("tab", KeyEvent.VK_TAB);
        SPECIAL_KEYS.put("space", KeyEvent.VK_SPACE);
        SPECIAL_KEYS.put("shift", KeyEvent.VK_SHIFT);
        SPECIAL_KEYS.put("ctrl", KeyEvent.VK_CONTROL);
        SPECIAL_KEYS.put("alt", KeyEvent.VK_ALT);
        SPECIAL_KEYS.put("windows", KeyEvent.VK_WINDOWS);
        SPECIAL_KEYS.put("win", KeyEvent.VK_WINDOWS);
        SPECIAL_KEYS.put("home", KeyEvent.VK_HOME);
        SPECIAL_KEYS.put("end", KeyEvent.VK_END);
        SPECIAL_KEYS.put("page_up", KeyEvent.VK_PAGE_UP);
        SPECIAL_KEYS.put("page_down", KeyEvent.VK_PAGE_DOWN);
        SPECIAL_KEYS.put("left", KeyEvent.VK_LEFT);
        SPECIAL_KEYS.put("right", KeyEvent.VK_RIGHT);
        SPECIAL_KEYS.put("up", KeyEvent.VK_UP);
        SPECIAL_KEYS.put("down", KeyEvent.VK_DOWN);
        
        // Function keys
        for (int i = 1; i <= 12; i++) {
            SPECIAL_KEYS.put("f" + i, KeyEvent.VK_F1 + (i - 1));
        }
    }
    
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Air Mouse Remote PC Server listening on port " + port);
        System.out.println("Ready for connections from Android app...");
        
        Robot robot = new Robot();
        robot.setAutoDelay(5);
        robot.setAutoWaitForIdle(true);
        
        Gson gson = new Gson();
        
        while (true) {
            Socket clientSocket = serverSocket.accept();
            System.out.println("Client connected: " + clientSocket.getInetAddress());
            
            new Thread(() -> handleClient(clientSocket, robot, gson)).start();
        }
    }
    
    private static void handleClient(Socket clientSocket, Robot robot, Gson gson) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    JsonObject command = gson.fromJson(line, JsonObject.class);
                    String type = command.get("type").getAsString();
                    
                    switch (type) {
                        case "mouse_move":
                            handleMouseMove(robot, command);
                            break;
                            
                        case "mouse_click":
                            handleMouseClick(robot, command);
                            break;
                            
                        case "mouse_press":
                            handleMousePress(robot, command);
                            break;
                            
                        case "mouse_release":
                            handleMouseRelease(robot, command);
                            break;
                            
                        case "mouse_scroll":
                            handleMouseScroll(robot, command);
                            break;
                            
                        case "key_press":
                            handleKeyPress(robot, command);
                            break;
                            
                        case "key_release":
                            handleKeyRelease(robot, command);
                            break;
                            
                        case "key_type":
                            handleKeyType(robot, command);
                            break;
                            
                        case "text_type":
                            handleTextType(robot, command);
                            break;
                            
                        case "key_combo":
                            handleKeyCombo(robot, command);
                            break;
                            
                        case "special_key":
                            handleSpecialKey(robot, command);
                            break;
                            
                        default:
                            System.out.println("Unknown command type: " + type);
                    }
                    
                } catch (Exception e) {
                    System.err.println("Error processing command: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        } catch (IOException e) {
            System.out.println("Client disconnected: " + clientSocket.getInetAddress());
        }
    }
    
    private static void handleMouseMove(Robot robot, JsonObject command) {
        int deltaX = command.get("x").getAsInt();
        int deltaY = command.get("y").getAsInt();
        
        java.awt.Point currentPos = java.awt.MouseInfo.getPointerInfo().getLocation();
        int newX = currentPos.x + deltaX;
        int newY = currentPos.y + deltaY;
        
        // Clamp to screen bounds
        java.awt.Dimension screenSize = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
        newX = Math.max(0, Math.min(newX, screenSize.width - 1));
        newY = Math.max(0, Math.min(newY, screenSize.height - 1));
        
        robot.mouseMove(newX, newY);
    }
    
    private static void handleMouseClick(Robot robot, JsonObject command) {
        String button = command.get("button").getAsString();
        int buttonMask = getButtonMask(button);
        
        if (buttonMask != -1) {
            robot.mousePress(buttonMask);
            robot.delay(50);
            robot.mouseRelease(buttonMask);
        }
    }
    
    private static void handleMousePress(Robot robot, JsonObject command) {
        String button = command.get("button").getAsString();
        int buttonMask = getButtonMask(button);
        
        if (buttonMask != -1) {
            robot.mousePress(buttonMask);
        }
    }
    
    private static void handleMouseRelease(Robot robot, JsonObject command) {
        String button = command.get("button").getAsString();
        int buttonMask = getButtonMask(button);
        
        if (buttonMask != -1) {
            robot.mouseRelease(buttonMask);
        }
    }
    
    private static void handleMouseScroll(Robot robot, JsonObject command) {
        int scrollX = command.has("scrollX") ? command.get("scrollX").getAsInt() : 0;
        int scrollY = command.has("scrollY") ? command.get("scrollY").getAsInt() : 0;
        
        // Use scrollY for vertical scrolling (most common)
        if (scrollY != 0) {
            int wheelRotation = (int) Math.signum(scrollY);
            int scrollAmount = Math.min(10, Math.abs(scrollY / 10) + 1);
            
            for (int i = 0; i < scrollAmount; i++) {
                robot.mouseWheel(wheelRotation);
                robot.delay(10);
            }
        }
    }
    
    private static void handleKeyPress(Robot robot, JsonObject command) {
        String key = command.get("key").getAsString();
        int keyCode = getKeyCode(key);
        
        if (keyCode != -1) {
            robot.keyPress(keyCode);
        }
    }
    
    private static void handleKeyRelease(Robot robot, JsonObject command) {
        String key = command.get("key").getAsString();
        int keyCode = getKeyCode(key);
        
        if (keyCode != -1) {
            robot.keyRelease(keyCode);
        }
    }
    
    private static void handleKeyType(Robot robot, JsonObject command) {
        String key = command.get("key").getAsString();
        int keyCode = getKeyCode(key);
        
        if (keyCode != -1) {
            robot.keyPress(keyCode);
            robot.delay(50);
            robot.keyRelease(keyCode);
        }
    }
    
    private static void handleTextType(Robot robot, JsonObject command) {
        String text = command.get("text").getAsString();
        
        for (char c : text.toCharArray()) {
            int keyCode = KeyEvent.getExtendedKeyCodeForChar(c);
            if (keyCode == KeyEvent.CHAR_UNDEFINED) {
                continue;
            }
            
            // Handle uppercase letters
            boolean needsShift = Character.isUpperCase(c) || "!@#$%^&*()_+{}|:\"<>?".indexOf(c) != -1;
            
            if (needsShift) {
                robot.keyPress(KeyEvent.VK_SHIFT);
            }
            
            robot.keyPress(keyCode);
            robot.delay(50);
            robot.keyRelease(keyCode);
            
            if (needsShift) {
                robot.keyRelease(KeyEvent.VK_SHIFT);
            }
            
            robot.delay(25);
        }
    }
    
    private static void handleKeyCombo(Robot robot, JsonObject command) {
        String key = command.get("key").getAsString();
        boolean ctrl = command.has("ctrl") && command.get("ctrl").getAsBoolean();
        boolean alt = command.has("alt") && command.get("alt").getAsBoolean();
        boolean shift = command.has("shift") && command.get("shift").getAsBoolean();
        
        int keyCode = getKeyCode(key);
        if (keyCode == -1) return;
        
        // Press modifier keys
        if (ctrl) robot.keyPress(KeyEvent.VK_CONTROL);
        if (alt) robot.keyPress(KeyEvent.VK_ALT);
        if (shift) robot.keyPress(KeyEvent.VK_SHIFT);
        
        // Press main key
        robot.keyPress(keyCode);
        robot.delay(50);
        robot.keyRelease(keyCode);
        
        // Release modifier keys in reverse order
        if (shift) robot.keyRelease(KeyEvent.VK_SHIFT);
        if (alt) robot.keyRelease(KeyEvent.VK_ALT);
        if (ctrl) robot.keyRelease(KeyEvent.VK_CONTROL);
    }
    
    private static void handleSpecialKey(Robot robot, JsonObject command) {
        String key = command.get("key").getAsString().toLowerCase();
        Integer keyCode = SPECIAL_KEYS.get(key);
        
        if (keyCode != null) {
            robot.keyPress(keyCode);
            robot.delay(50);
            robot.keyRelease(keyCode);
        } else {
            System.out.println("Unknown special key: " + key);
        }
    }
    
    private static int getButtonMask(String button) {
        switch (button.toLowerCase()) {
            case "left":
                return InputEvent.BUTTON1_DOWN_MASK;
            case "right":
                return InputEvent.BUTTON3_DOWN_MASK;
            case "middle":
                return InputEvent.BUTTON2_DOWN_MASK;
            default:
                return -1;
        }
    }
    
    private static int getKeyCode(String key) {
        if (key.length() == 1) {
            return KeyEvent.getExtendedKeyCodeForChar(key.charAt(0));
        }
        
        Integer specialKey = SPECIAL_KEYS.get(key.toLowerCase());
        return specialKey != null ? specialKey : -1;
    }
}
