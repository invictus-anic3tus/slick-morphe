package slick.android;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

/** Draws Slick's own button where Slack's composer toolbar would draw its smiley. */
public final class EmojiKey {
  private EmojiKey() {}

  // TEMPORARY test reporting. Remove before opening a pull request.
  private static final Set<String> reported = new HashSet<>();

  private static synchronized void report(String message, Throwable error) {
    if (!reported.add(message)) return;
    new Handler(Looper.getMainLooper())
        .post(() -> {
          try {
            Context context =
                (Context)
                    Class.forName("android.app.ActivityThread")
                        .getMethod("currentApplication")
                        .invoke(null);
            String shown = "Slick test: " + message;
            if (error != null) {
              context
                  .getSystemService(ClipboardManager.class)
                  .setPrimaryClip(
                      ClipData.newPlainText("Slick test", Log.getStackTraceString(error)));
              shown += " (details copied)";
            }
            Toast.makeText(context, shown, Toast.LENGTH_LONG).show();
          } catch (Exception e) {
            Log.w("Slick", "Test report failed", e);
          }
        });
  }

  /** Returns false to let Slack draw its own button. */
  public static boolean compose(
      String label,
      boolean enabled,
      Object painter,
      boolean indicator,
      String name,
      Object onClick,
      Object composer) {
    if (!"EMOJI".equals(name)) {
      report("saw button " + name, null);
      return false;
    }
    Method androidView;
    Object factory, update;
    try {
      ClassLoader loader = EmojiKey.class.getClassLoader();
      Class<?> function0 = Class.forName("kotlin.jvm.functions.Function0", false, loader);
      Class<?> function1 = Class.forName("kotlin.jvm.functions.Function1", false, loader);
      Method click = function0.getMethod("invoke");
      androidView =
          Class.forName("androidx.compose.ui.viewinterop.AndroidViewBindingKt", false, loader)
              .getMethod(
                  "AndroidView",
                  function1,
                  Class.forName("androidx.compose.ui.Modifier", false, loader),
                  function1,
                  Class.forName("androidx.compose.runtime.Composer", false, loader),
                  int.class,
                  int.class);
      factory = lambda(function1, argument -> create((Context) argument));
      update =
          lambda(
              function1,
              argument -> {
                bind((ImageButton) argument, label, enabled, click, onClick);
                return null;
              });
    } catch (ReflectiveOperationException | RuntimeException e) {
      report("could not set up the button", e);
      Log.w("Slick", "Emoji button unavailable", e);
      return false;
    }
    try {
      // Bit 2 of the last argument keeps the default modifier.
      androidView.invoke(null, factory, null, update, composer, 0, 2);
      report("drew the new emoji button", null);
    } catch (ReflectiveOperationException e) {
      // The composition is already half built, so drawing Slack's button now would corrupt it.
      throw new IllegalStateException("Slick emoji button failed", e);
    }
    return true;
  }

  private interface Body {
    Object run(Object argument);
  }

  private static Object lambda(Class<?> type, Body body) {
    InvocationHandler handler =
        (proxy, method, args) -> {
          switch (method.getName()) {
            case "invoke":
              return body.run(args[0]);
            case "equals":
              return proxy == args[0];
            case "hashCode":
              return System.identityHashCode(proxy);
            default:
              return "SlickLambda";
          }
        };
    return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }

  private static View create(Context context) {
    ImageButton button = new ImageButton(context);
    int size = dp(context, 40);
    button.setMinimumWidth(size);
    button.setMinimumHeight(size);
    int padding = dp(context, 9);
    button.setPadding(padding, padding, padding, padding);
    button.setScaleType(ImageView.ScaleType.FIT_CENTER);
    TypedValue ripple = new TypedValue();
    context
        .getTheme()
        .resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
    button.setBackgroundResource(ripple.resourceId);
    int smiley =
        context.getResources().getIdentifier("emoji", "drawable", context.getPackageName());
    button.setImageResource(smiley);
    button.setImageTintList(ColorStateList.valueOf(0xff868686));
    return button;
  }

  private static void bind(
      ImageButton button, String label, boolean enabled, Method click, Object onClick) {
    button.setContentDescription(label);
    button.setEnabled(enabled);
    button.setAlpha(enabled ? 1f : 0.4f);
    button.setOnClickListener(view -> {
      try {
        click.invoke(onClick);
      } catch (ReflectiveOperationException e) {
        Log.w("Slick", "Emoji picker did not open", e);
      }
    });
    button.setOnLongClickListener(view -> {
      Toast.makeText(view.getContext(), "Slick: long press works", Toast.LENGTH_SHORT).show();
      return true;
    });
  }

  private static int dp(Context context, int value) {
    return Math.round(value * context.getResources().getDisplayMetrics().density);
  }
}
