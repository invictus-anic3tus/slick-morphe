package slick.android;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Draws Slick's own button where Slack's composer toolbar would draw its smiley. */
public final class EmojiKey {
  private EmojiKey() {}

  /** Returns false to let Slack draw its own button. */
  public static boolean compose(
      String label,
      boolean enabled,
      Object painter,
      boolean indicator,
      String name,
      Object onClick,
      Object composer) {
    if (!"EMOJI".equals(name)) return false;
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
    } catch (ReflectiveOperationException e) {
      Log.w("Slick", "Emoji button unavailable", e);
      return false;
    }
    try {
      // Bit 2 of the last argument keeps the default modifier.
      androidView.invoke(null, factory, null, update, composer, 0, 2);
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
