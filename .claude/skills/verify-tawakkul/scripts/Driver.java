import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.UiAutomation;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Base64;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class Driver {
  static UiAutomation ui;

  static class Node {
    AccessibilityNodeInfo info;
    AccessibilityNodeInfo control;
    Rect bounds = new Rect();
    int windowType;
    String window;

    String text() { return clean(info.getText()); }

    String description() { return clean(info.getContentDescription()); }

    String state() { return clean(info.getStateDescription()); }

    boolean says(String label, boolean exact) {
      for (String part : new String[] {text(), description(), state()}) {
        if (exact ? part.equals(label) : part.contains(label)) return true;
      }
      return false;
    }

    JSONObject json() throws Exception {
      return new JSONObject()
          .put("window", window)
          .put("text", text())
          .put("description", description())
          .put("state", state())
          .put("bounds", bounds.flattenToString())
          .put("clickable", control.isClickable())
          .put("selected", control.isSelected() || control.isChecked())
          .put("enabled", control.isEnabled())
          .put("focused", info.isFocused())
          .put("visible", info.isVisibleToUser());
    }
  }

  static String clean(CharSequence text) {
    return text == null ? "" : text.toString().replace('\u00A0', ' ').replaceAll("[\u200E\u200F\u2066-\u2069]", "").trim();
  }

  static void connect() throws Exception {
    HandlerThread thread = new HandlerThread("driver");
    thread.start();
    Class<?> type = Class.forName("android.app.IUiAutomationConnection");
    Object connection = Class.forName("android.app.UiAutomationConnection").getDeclaredConstructor().newInstance();
    ui = UiAutomation.class.getDeclaredConstructor(Looper.class, type).newInstance(thread.getLooper(), connection);
    UiAutomation.class.getMethod("connect", int.class).invoke(ui, 1);
    AccessibilityServiceInfo info = ui.getServiceInfo();
    info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
    ui.setServiceInfo(info);
  }

  static void settle() {
    try {
      ui.waitForIdle(400, 5000);
    } catch (Exception stillMoving) {
      SystemClock.sleep(200);
    }
  }

  static void collect(
      AccessibilityNodeInfo info, AccessibilityNodeInfo control, AccessibilityWindowInfo window, List<Node> nodes) {
    if (info == null) return;
    Node node = new Node();
    node.info = info;
    boolean acts = info.isClickable() || info.isCheckable() || info.isEditable() || info.isScrollable();
    node.control = acts || control == null ? info : control;
    node.windowType = window.getType();
    node.window = clean(window.getTitle());
    info.getBoundsInScreen(node.bounds);
    nodes.add(node);
    for (int i = 0; i < info.getChildCount(); i++) collect(info.getChild(i), node.control, window, nodes);
  }

  static List<List<Node>> windows() throws Exception {
    long end = SystemClock.uptimeMillis() + 10000;
    while (SystemClock.uptimeMillis() < end) {
      List<List<Node>> windows = readWindows();
      for (List<Node> nodes : windows) {
        for (Node node : nodes) {
          boolean labelled = !node.text().isEmpty() || !node.description().isEmpty();
          if (labelled && node.windowType == AccessibilityWindowInfo.TYPE_APPLICATION && node.info.isVisibleToUser()) {
            return windows;
          }
        }
      }
      SystemClock.sleep(200);
    }
    throw new IllegalStateException("no app window shows anything readable");
  }

  static List<List<Node>> readWindows() throws Exception {
    UiAutomation.class.getMethod("clearCache").invoke(ui);
    List<List<Node>> windows = new ArrayList<>();
    for (AccessibilityWindowInfo window : ui.getWindows()) {
      List<Node> nodes = new ArrayList<>();
      collect(window.getRoot(), null, window, nodes);
      windows.add(nodes);
    }
    return windows;
  }

  static List<Node> matching(List<Node> nodes, String label, boolean exact) {
    List<Node> found = new ArrayList<>();
    for (Node node : nodes) {
      if (node.windowType != AccessibilityWindowInfo.TYPE_APPLICATION || !node.info.isVisibleToUser()) continue;
      boolean inside = false;
      for (Node outer : found) inside |= outer.bounds.contains(node.bounds);
      if (node.says(label, exact) && !inside) found.add(node);
    }
    return found;
  }

  static List<Node> find(String label) throws Exception {
    return find(windows(), label);
  }

  static boolean appIsOpen(List<List<Node>> windows) {
    for (List<Node> nodes : windows) {
      for (Node node : nodes) {
        if ("com.tawakkul.tawakkul".contentEquals(String.valueOf(node.info.getPackageName()))) return true;
      }
    }
    return false;
  }

  static List<Node> find(List<List<Node>> windows, String label) {
    for (boolean exact : new boolean[] {true, false}) {
      for (List<Node> nodes : windows) {
        List<Node> found = matching(nodes, label, exact);
        if (!found.isEmpty()) return found;
      }
    }
    return new ArrayList<>();
  }

  static Node one(String label, int nth, long timeout) throws Exception {
    long end = SystemClock.uptimeMillis() + timeout;
    List<Node> found = find(label);
    while (found.isEmpty() && SystemClock.uptimeMillis() < end) {
      SystemClock.sleep(200);
      found = find(label);
    }
    if (found.isEmpty()) throw new IllegalStateException("nothing visible is labelled: " + label);
    if (nth == 0 && found.size() > 1) {
      StringBuilder all = new StringBuilder("several nodes match, pass --nth: " + label);
      for (Node node : found) all.append("\n  ").append(node.json());
      throw new IllegalStateException(all.toString());
    }
    if (nth > found.size()) throw new IllegalStateException("only " + found.size() + " match: " + label);
    return found.get(Math.max(nth, 1) - 1);
  }

  static void send(long down, int action, float[][] points) {
    MotionEvent.PointerProperties[] pointers = new MotionEvent.PointerProperties[points.length];
    MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[points.length];
    for (int i = 0; i < points.length; i++) {
      pointers[i] = new MotionEvent.PointerProperties();
      pointers[i].id = i;
      pointers[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
      coords[i] = new MotionEvent.PointerCoords();
      coords[i].x = points[i][0];
      coords[i].y = points[i][1];
      coords[i].pressure = 1;
      coords[i].size = 1;
    }
    ui.injectInputEvent(
        MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, points.length, pointers, coords,
            0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0),
        true);
  }

  static void gesture(float[][] from, float[][] to, int millis) {
    long down = SystemClock.uptimeMillis();
    int second = 1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT;
    send(down, MotionEvent.ACTION_DOWN, new float[][] {from[0]});
    if (from.length == 2) send(down, MotionEvent.ACTION_POINTER_DOWN | second, from);
    int steps = Math.max(2, millis / 16);
    for (int step = 1; step <= steps; step++) {
      SystemClock.sleep(16);
      float part = (float) step / steps;
      float[][] now = new float[from.length][2];
      for (int i = 0; i < from.length; i++) {
        now[i][0] = from[i][0] + (to[i][0] - from[i][0]) * part;
        now[i][1] = from[i][1] + (to[i][1] - from[i][1]) * part;
      }
      send(down, MotionEvent.ACTION_MOVE, now);
    }
    if (from.length == 2) send(down, MotionEvent.ACTION_POINTER_UP | second, to);
    send(down, MotionEvent.ACTION_UP, new float[][] {to[0]});
  }

  static void press(float x, float y, int millis) {
    long down = SystemClock.uptimeMillis();
    send(down, MotionEvent.ACTION_DOWN, new float[][] {{x, y}});
    SystemClock.sleep(millis);
    send(down, MotionEvent.ACTION_UP, new float[][] {{x, y}});
  }

  static void setText(String text) throws Exception {
    for (List<Node> nodes : windows()) {
      for (Node node : nodes) {
        if (!node.info.isEditable() || !node.info.isFocused()) continue;
        Bundle arguments = new Bundle();
        arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        if (!node.info.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)) {
          throw new IllegalStateException("the field refused the text");
        }
        return;
      }
    }
    throw new IllegalStateException("no text field has focus");
  }

  static float number(String text) { return Float.parseFloat(text); }

  static String decode(String text) throws Exception { return new String(Base64.decode(text, 0), "UTF-8"); }

  static Object run(String[] args) throws Exception {
    settle();
    switch (args[0]) {
      case "see": {
        JSONArray all = new JSONArray();
        for (List<Node> nodes : windows()) {
          for (Node node : nodes) {
            if (node.windowType != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            if (!node.text().isEmpty() || !node.description().isEmpty() || !node.state().isEmpty()) {
              all.put(node.json());
            }
          }
        }
        return all;
      }
      case "press": {
        Node node = one(decode(args[1]), Integer.parseInt(args[2]), 10000);
        press(node.bounds.exactCenterX(), node.bounds.exactCenterY(), Integer.parseInt(args[3]));
        settle();
        return node.json();
      }
      case "wait":
        return one(decode(args[1]), 1, Long.parseLong(args[2])).json();
      case "gone": {
        long end = SystemClock.uptimeMillis() + Long.parseLong(args[2]);
        while (true) {
          List<List<Node>> windows = windows();
          if (!appIsOpen(windows)) throw new IllegalStateException("Tawakkul is not on screen");
          if (find(windows, decode(args[1])).isEmpty()) return "gone";
          if (SystemClock.uptimeMillis() > end) throw new IllegalStateException("still visible: " + decode(args[1]));
          SystemClock.sleep(200);
        }
      }
      case "at":
        press(number(args[1]), number(args[2]), Integer.parseInt(args[3]));
        break;
      case "swipe":
        gesture(new float[][] {{number(args[1]), number(args[2])}}, new float[][] {{number(args[3]), number(args[4])}}, 250);
        break;
      case "pinch": {
        float x = number(args[1]), y = number(args[2]), from = number(args[3]), to = number(args[4]);
        gesture(new float[][] {{x, y - from}, {x, y + from}}, new float[][] {{x, y - to}, {x, y + to}}, 400);
        break;
      }
      case "text":
        setText(decode(args[1]));
        break;
      default:
        throw new IllegalArgumentException(args[0]);
    }
    settle();
    return "done";
  }

  public static void main(String[] args) throws Exception {
    PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
    JSONObject reply = new JSONObject();
    try {
      connect();
      reply.put("ok", run(args));
    } catch (Throwable error) {
      reply.put("error", error.getMessage() == null ? error.toString() : error.getMessage());
    }
    out.println("DRIVER " + reply);
    System.exit(0);
  }
}
