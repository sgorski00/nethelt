package pl.sgorski.nethelt.webapi.benchmark;

import java.util.function.ToLongFunction;

/** {@code call} runs the operation once on the given application and returns its time in ns. */
record Operation(String name, String layer, ToLongFunction<App> call) {}
