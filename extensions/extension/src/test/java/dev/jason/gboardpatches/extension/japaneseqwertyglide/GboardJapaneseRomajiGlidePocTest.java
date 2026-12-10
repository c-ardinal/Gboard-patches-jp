package dev.jason.gboardpatches.extension.japaneseqwertyglide;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
public final class GboardJapaneseRomajiGlidePocTest {
    private static final String[] ROWS = {"qwertyuiop", "asdfghjkl-", "zxcvbnm"};

    @Before
    public void reset() {
        GboardJapaneseRomajiGlidePoc.resetForTest();
    }

    @Test
    public void cornerDecodeKeepsStartTurnsAndEnd() throws Exception {
        List<GboardJapaneseRomajiGlidePoc.KeyCenter> keys =
                GboardJapaneseRomajiGlidePoc.keyCenters(layout(), false);
        List<GboardJapaneseRomajiGlidePoc.Point> points = new ArrayList<GboardJapaneseRomajiGlidePoc.Point>();
        line(points, center('k'), center('a'), 30);
        line(points, center('a'), center('q'), 10);
        Assert.assertEquals("kjhgfdsaq", GboardJapaneseRomajiGlidePoc.path(points, keys));
        Assert.assertEquals("kaq", GboardJapaneseRomajiGlidePoc.corners(points, keys));
    }

    @Test
    public void originPlusHalfSizeGeometryDecodesAStraightStroke() throws Exception {
        FakeLayout layout = new FakeLayout();
        for (int row = 0; row < ROWS.length; row++) {
            for (int column = 0; column < ROWS[row].length(); column++) {
                char letter = ROWS[row].charAt(column);
                float[] c = center(letter);
                layout.g.add(new FakeKey(letter, c[0] - 5, c[1] - 10, 10, 20));
            }
        }
        Assert.assertEquals("no", GboardJapaneseRomajiGlidePoc.decode(layout, stroke('n', 'o')));
    }

    @Test
    public void parallelFloatListsAreReadAsPoints() throws Exception {
        FakeParallelTouch touch = new FakeParallelTouch();
        touch.a = Arrays.asList(1f, 2f, 3f);
        touch.b = Arrays.asList(4f, 5f, 6f);
        List<GboardJapaneseRomajiGlidePoc.Point> points = GboardJapaneseRomajiGlidePoc.extractPoints(touch);
        Assert.assertEquals(3, points.size());
        Assert.assertEquals(3f, points.get(2).x, 0f);
        Assert.assertEquals(6f, points.get(2).y, 0f);
    }

    @Test
    public void lettersAndLongVowelKeyMapToRomajiCharacters() {
        Assert.assertEquals('a', GboardJapaneseRomajiGlidePoc.letter('A'));
        Assert.assertEquals('z', GboardJapaneseRomajiGlidePoc.letter('z'));
        Assert.assertEquals('-', GboardJapaneseRomajiGlidePoc.letter(0x30FC));
        Assert.assertEquals(0, GboardJapaneseRomajiGlidePoc.letter(-5));
    }

    @Test
    public void finalStrokeIsConsumedAndSentWhileOtherEventsPassThrough() {
        Object manager = new Object();
        final List<String> sent = new ArrayList<String>();
        GboardJapaneseRomajiGlidePoc.Sender sender = new GboardJapaneseRomajiGlidePoc.Sender() {
            @Override
            public void send(GboardJapaneseRomajiGlidePoc.Stroke stroke) {
                if (!stroke.readings.isEmpty()) sent.add(texts(stroke.readings));
            }

            @Override
            public void preview(Object manager, List<String> readings) {
            }

            @Override
            public void clearPreview(Object manager) {
            }
        };
        Assert.assertFalse(GboardJapaneseRomajiGlidePoc.handle(null, manager,
                new FakeEvent(-10044, layout()), sender));
        Assert.assertTrue(GboardJapaneseRomajiGlidePoc.handle(null, manager,
                new FakeEvent(-10028, null), sender));
        Assert.assertTrue(GboardJapaneseRomajiGlidePoc.handle(null, manager,
                new FakeEvent(-10029, stroke('s', 'u')), sender));
        Assert.assertEquals(Arrays.asList("す"), sent);
        Assert.assertFalse(GboardJapaneseRomajiGlidePoc.handle(null, manager,
                new FakeEvent('a', null), sender));
    }

    @Test
    public void firstDecodedStrokeCopiesTheDiagnosticReportToTheClipboard() {
        FakeManager manager = new FakeManager();
        manager.a = org.robolectric.RuntimeEnvironment.getApplication();
        GboardJapaneseRomajiGlidePoc.Sender sender = new GboardJapaneseRomajiGlidePoc.Sender() {
            @Override
            public void send(GboardJapaneseRomajiGlidePoc.Stroke stroke) {
            }

            @Override
            public void preview(Object manager, List<String> readings) {
            }

            @Override
            public void clearPreview(Object manager) {
            }
        };
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10044, layout()), sender);
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10029, stroke('s', 'u')), sender);
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                manager.a.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
        String copied = String.valueOf(clipboard.getPrimaryClip().getItemAt(0).getText());
        Assert.assertTrue(copied, copied.contains("poc: kana layout"));
        Assert.assertTrue(copied, copied.contains("poc: touch"));
        Assert.assertTrue(copied, copied.contains("hiragana=す"));
    }

    @Test
    public void loadedBackendDecodesWithNormalizedPointsAndAppliesTheLayoutOnce() {
        final List<float[]> layouts = new ArrayList<float[]>();
        final List<float[]> strokes = new ArrayList<float[]>();
        GboardJapaneseRomajiGlidePoc.setBackendForTest(new GboardRomajiGlideBackend() {
            @Override
            public void setLayout(float[] coords, byte[] mask) {
                layouts.add(coords);
            }

            @Override
            public List<GboardRomajiReading> decode(float[] packedPoints) {
                strokes.add(packedPoints);
                return Arrays.asList(new GboardRomajiReading("あした", -1.5), new GboardRomajiReading("あいた", -3));
            }
        });
        Object manager = new Object();
        final List<String> sent = new ArrayList<String>();
        GboardJapaneseRomajiGlidePoc.Sender sender = new GboardJapaneseRomajiGlidePoc.Sender() {
            @Override
            public void send(GboardJapaneseRomajiGlidePoc.Stroke stroke) {
                if (!stroke.readings.isEmpty()) sent.add(texts(stroke.readings));
            }

            @Override
            public void preview(Object manager, List<String> readings) {
            }

            @Override
            public void clearPreview(Object manager) {
            }
        };
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10044, sizedLayout()), sender);
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10029, timedStroke()), sender);
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10029, timedStroke()), sender);
        Assert.assertEquals(Arrays.asList("あした,あいた", "あした,あいた"), sent);
        Assert.assertEquals(1, layouts.size());
        Assert.assertEquals(2, strokes.size());
        float[] packed = strokes.get(0);
        Assert.assertEquals(9, packed.length);
        Assert.assertEquals(14f, packed[5], 0f);
        Assert.assertTrue(packed[0] >= 0f && packed[0] <= 1f);
    }

    @Test
    public void inProgressStrokesPreviewThrottledReadingsAndTheFinalStrokeClearsThem() {
        java.util.concurrent.Executor direct = new java.util.concurrent.Executor() {
            @Override
            public void execute(Runnable task) {
                task.run();
            }
        };
        GboardJapaneseRomajiGlidePoc.setPreviewExecutorsForTest(direct, direct);
        GboardJapaneseRomajiGlidePoc.setBackendForTest(new GboardRomajiGlideBackend() {
            @Override
            public void setLayout(float[] coords, byte[] mask) {
            }

            @Override
            public List<GboardRomajiReading> decode(float[] packedPoints) {
                return Arrays.asList(new GboardRomajiReading("あした", -1), new GboardRomajiReading("あいた", -2),
                        new GboardRomajiReading("あしだ", -3), new GboardRomajiReading("あさ", -4));
            }
        });
        final List<String> events = new ArrayList<String>();
        GboardJapaneseRomajiGlidePoc.Sender sender = new GboardJapaneseRomajiGlidePoc.Sender() {
            @Override
            public void send(GboardJapaneseRomajiGlidePoc.Stroke stroke) {
                events.add("send:" + texts(stroke.readings));
            }

            @Override
            public void preview(Object manager, List<String> readings) {
                events.add("preview:" + readings);
            }

            @Override
            public void clearPreview(Object manager) {
                events.add("clear");
            }
        };
        Object manager = new Object();
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10044, sizedLayout()), sender);
        Assert.assertTrue(GboardJapaneseRomajiGlidePoc.handle(null, manager,
                new FakeEvent(-10028, timedStroke()), sender));
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10028, timedStroke()), sender);
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10029, timedStroke()), sender);
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent('a', null), sender);
        Assert.assertEquals(Arrays.asList("preview:[あした, あいた, あしだ]", "clear",
                "send:あした,あいた,あしだ,あさ"), events);
    }

    @Test
    public void endpointKeysAreTheLettersNearestToTheFirstAndLastPoint() {
        String[] endpoints = GboardJapaneseRomajiGlidePoc.endpointKeys(layout(), stroke('s', 'u'));
        Assert.assertEquals('s', endpoints[0].charAt(0));
        Assert.assertEquals('u', endpoints[1].charAt(0));
        Assert.assertEquals(GboardJapaneseRomajiGlidePoc.ENDPOINT_KEYS, endpoints[0].length());
        Assert.assertArrayEquals(new String[] {"", ""}, GboardJapaneseRomajiGlidePoc.endpointKeys(null, null));
    }

    @Test
    public void backendWithoutReadingsFallsBackToTheNaiveDecoder() {
        GboardJapaneseRomajiGlidePoc.setBackendForTest(new GboardRomajiGlideBackend() {
            @Override
            public void setLayout(float[] coords, byte[] mask) {
            }

            @Override
            public List<GboardRomajiReading> decode(float[] packedPoints) {
                return new ArrayList<GboardRomajiReading>();
            }
        });
        Object manager = new Object();
        final List<String> sent = new ArrayList<String>();
        GboardJapaneseRomajiGlidePoc.Sender sender = new GboardJapaneseRomajiGlidePoc.Sender() {
            @Override
            public void send(GboardJapaneseRomajiGlidePoc.Stroke stroke) {
                if (!stroke.readings.isEmpty()) sent.add(texts(stroke.readings));
            }

            @Override
            public void preview(Object manager, List<String> readings) {
            }

            @Override
            public void clearPreview(Object manager) {
            }
        };
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10044, sizedLayout()), sender);
        GboardJapaneseRomajiGlidePoc.handle(null, manager, new FakeEvent(-10029, stroke('s', 'u')), sender);
        Assert.assertEquals(Arrays.asList("す"), sent);
    }

    @Test
    public void describeDumpsNestedProtoShapes() {
        FakeTouch touch = new FakeTouch();
        touch.a.add(new FakeTouchPoint(1, 2));
        String dump = GboardJapaneseRomajiGlidePoc.describe(touch, 0, new IdentityHashMap<Object, Boolean>());
        Assert.assertTrue(dump, dump.contains("a:List=[size=1"));
        Assert.assertTrue(dump, dump.contains("a:float=1.0"));
    }

    private static FakeLayout sizedLayout() {
        FakeLayout layout = new FakeLayout();
        for (String row : ROWS) {
            for (char letter : row.toCharArray()) {
                float[] c = center(letter);
                layout.g.add(new FakeKey(letter == '-' ? 0x30FC : letter, c[0], c[1], 100, 100));
            }
        }
        return layout;
    }

    private static FakeTouch timedStroke() {
        FakeTouch touch = new FakeTouch();
        float[] a = center('a');
        float[] s = center('s');
        float[] i = center('i');
        touch.a.add(new FakeTouchPoint(a[0], a[1], 0));
        touch.a.add(new FakeTouchPoint(s[0], s[1], 14));
        touch.a.add(new FakeTouchPoint(i[0], i[1], 30));
        return touch;
    }

    private static FakeTouch stroke(char from, char to) {
        List<GboardJapaneseRomajiGlidePoc.Point> points = new ArrayList<GboardJapaneseRomajiGlidePoc.Point>();
        line(points, center(from), center(to), 20);
        FakeTouch touch = new FakeTouch();
        for (GboardJapaneseRomajiGlidePoc.Point point : points) {
            touch.a.add(new FakeTouchPoint(point.x, point.y));
        }
        return touch;
    }

    private static FakeLayout layout() {
        FakeLayout layout = new FakeLayout();
        for (String row : ROWS) {
            for (char letter : row.toCharArray()) {
                float[] c = center(letter);
                layout.g.add(new FakeKey(letter == '-' ? 0x30FC : letter, c[0], c[1]));
            }
        }
        layout.g.add(new FakeKey(-5, 950, 250));
        return layout;
    }

    private static float[] center(char letter) {
        for (int row = 0; row < ROWS.length; row++) {
            int column = ROWS[row].indexOf(letter);
            if (column >= 0) {
                return new float[] {50 + column * 100 + row * 30, 50 + row * 100};
            }
        }
        throw new IllegalArgumentException(String.valueOf(letter));
    }

    private static void line(List<GboardJapaneseRomajiGlidePoc.Point> points, float[] from, float[] to, int steps) {
        for (int step = 0; step <= steps; step++) {
            float t = step / (float) steps;
            points.add(new GboardJapaneseRomajiGlidePoc.Point(
                    from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t));
        }
    }

    public static final class FakeManager {
        public android.content.Context a;
    }

    public static final class FakeLayout {
        public float e = 1000;
        public float f = 300;
        public List<FakeKey> g = new ArrayList<FakeKey>();
    }

    public static final class FakeKey {
        public int d;
        public float a;
        public float b;
        public float c;
        public float h;

        FakeKey(int code, float x, float y) {
            this(code, x, y, 0, 0);
        }

        FakeKey(int code, float x, float y, float width, float height) {
            d = code;
            a = x;
            b = y;
            c = width;
            h = height;
        }
    }

    public static final class FakeTouch {
        public boolean d = true;
        public List<FakeTouchPoint> a = new ArrayList<FakeTouchPoint>();
    }

    public static final class FakeTouchPoint {
        public float a;
        public float b;
        public long c;

        FakeTouchPoint(float x, float y) {
            a = x;
            b = y;
        }

        FakeTouchPoint(float x, float y, long time) {
            a = x;
            b = y;
            c = time;
        }
    }

    public static final class FakeParallelTouch {
        public List<Float> a;
        public List<Float> b;
    }

    public static final class FakeEvent {
        public Object[] b;

        FakeEvent(int code, Object data) {
            b = new Object[] {new FakeAction(code, data)};
        }
    }

    public static final class FakeAction {
        public int c;
        public Object e;

        FakeAction(int code, Object data) {
            c = code;
            e = data;
        }
    }

    private static String texts(List<GboardRomajiReading> readings) {
        StringBuilder joined = new StringBuilder();
        for (GboardRomajiReading reading : readings) {
            if (joined.length() > 0) {
                joined.append(',');
            }
            joined.append(reading.text);
        }
        return joined.toString();
    }
}
