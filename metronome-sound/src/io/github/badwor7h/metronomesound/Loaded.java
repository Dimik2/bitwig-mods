package io.github.badwor7h.metronomesound;

import com.bitwig.base.async.PPR; // called with a result when a task is done

import java.util.function.Consumer;

/** Passes on what Bitwig answers when a device has loaded. */
final class Loaded implements PPR {
    private final Consumer<Object> then;

    Loaded(Consumer<Object> then) { this.then = then; }

    @Override
    public void beI(Object result) { then.accept(result); }

    @Override
    public void beI(Exception failure) {
        MetronomeSound.log("loading the device failed", failure);
    }
}
