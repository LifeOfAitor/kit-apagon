# When R8 inlines the IDN mapping table of OkHttp into its hostname code, the JIT of some phones compiles that method
# wrongly and the app dies with a native crash the next time it reads an address. It happened on the Galaxy A51
# every time the municipality was chosen after using the Wikipedia (decision 0027). Keeping the table in methods of
# its own avoids it; the task checkOkHttpHostnameInlining fails the build if R8 inlines it again.
-keep,allowobfuscation class okhttp3.internal.idn.** { <fields>; <methods>; }
