import io

SHADOW_S = '''            android:shadowColor="#E6000000"
            android:shadowDx="0"
            android:shadowDy="1"
            android:shadowRadius="6"'''

SHADOW = '''                        android:shadowColor="#E6000000"
                        android:shadowDx="0"
                        android:shadowDy="1"
                        android:shadowRadius="6"'''

HEAD = '''<?xml version="1.0" encoding="utf-8"?>
<!-- Every child is a TextView, an ImageView, a LinearLayout or a FrameLayout: RemoteViews
     inflates only the framework's whitelisted classes.
     No background on the root, so the wallpaper shows through. Each day is a
     deep tonal colour in a drawable, faded by the fill view's own alpha, and
     the number and state word are bounded by the cell so nothing can spill. -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="18dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:gravity="center_vertical">

        <TextView
            android:id="@+id/prev"
            android:layout_width="40dp"
            android:layout_height="38dp"
            android:gravity="center"
            android:text="\\u2039"
            android:textColor="#FFFFFF"
            android:textSize="22sp"
            android:fontFamily="sans-serif-light"
{shadow_s} />

        <TextView
            android:id="@+id/month"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:fontFamily="sans-serif-light"
            android:gravity="center"
            android:letterSpacing="0.02"
            android:maxLines="1"
            android:text="@string/widget_preview_month"
            android:textColor="#FFFFFF"
            android:textSize="20sp"
{shadow_s} />

        <TextView
            android:id="@+id/next"
            android:layout_width="40dp"
            android:layout_height="38dp"
            android:gravity="center"
            android:text="\\u203a"
            android:textColor="#FFFFFF"
            android:textSize="22sp"
            android:fontFamily="sans-serif-light"
{shadow_s} />
    </LinearLayout>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="10dp"
        android:orientation="horizontal">
'''

WD = '''
        <TextView
            android:id="@+id/wd{}"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:fontFamily="sans-serif-light"
            android:gravity="center"
            android:letterSpacing="0.02"
            android:maxLines="1"
            android:textColor="#F2FFFFFF"
            android:textSize="10sp"
{shadow_s} />
'''

MID = '''    </LinearLayout>

    <LinearLayout
        android:id="@+id/grid"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:layout_marginTop="8dp"
        android:orientation="vertical">
'''

ROW_HEAD = '''
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:orientation="horizontal">
'''

CELL = '''
            <FrameLayout
                android:id="@+id/cell{}"
                android:layout_width="0dp"
                android:layout_height="match_parent"
                android:layout_weight="1"
                android:layout_margin="3dp">

                <ImageView
                    android:id="@+id/fill{}"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:alpha="0.85"
                    android:importantForAccessibility="no"
                    android:scaleType="fitXY"
                    android:src="@drawable/day_fill"
                    android:visibility="invisible" />

                <TextView
                    android:id="@+id/ring{}"
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:background="@drawable/day_ring"
                    android:visibility="invisible" />

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="match_parent"
                    android:gravity="center"
                    android:orientation="vertical">

                    <TextView
                        android:id="@+id/num{}"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:fontFamily="sans-serif-medium"
                        android:gravity="center"
                        android:includeFontPadding="false"
                        android:maxLines="1"
                        android:textColor="#FFFFFF"
                        android:textSize="16sp"
{shadow} />

                    <TextView
                        android:id="@+id/word{}"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="1dp"
                        android:ellipsize="end"
                        android:fontFamily="sans-serif-light"
                        android:gravity="center"
                        android:includeFontPadding="false"
                        android:maxLines="1"
                        android:textColor="#F2FFFFFF"
                        android:textSize="9sp"
{shadow} />
                </LinearLayout>
            </FrameLayout>
'''

ROW_TAIL = '''        </LinearLayout>
'''

TAIL = '''    </LinearLayout>
</LinearLayout>
'''

out = io.StringIO()
out.write(HEAD.format(shadow_s=SHADOW_S))
for d in range(7):
    out.write(WD.format(d, shadow_s=SHADOW_S))
out.write(MID)
for r in range(6):
    out.write(ROW_HEAD)
    for c in range(7):
        n = r * 7 + c
        out.write(CELL.format(n, n, n, n, n, shadow=SHADOW))
    out.write(ROW_TAIL)
out.write(TAIL)

open('src/main/res/layout/widget.xml', 'w', encoding='utf-8').write(out.getvalue())
print("written", len(out.getvalue()), "bytes")
