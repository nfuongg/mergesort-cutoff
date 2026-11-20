package cutoff;

import java.util.Arrays;

public final class Verify {
    private Verify() {}

    public static void checkSorted(Comparable[] a) {
        for (int i = 1; i < a.length; i++)
            if (a[i].compareTo(a[i - 1]) < 0)
                throw new AssertionError("Not sorted at i=" + i);
    }

    public static void checkSorted(int[] a) {
        for (int i = 1; i < a.length; i++)
            if (a[i] < a[i - 1])
                throw new AssertionError("Not sorted at i=" + i);
    }

    public static long checksum(Object[] a) {
        return Arrays.hashCode(a);
    }

    public static long checksum(int[] a) {
        return Arrays.hashCode(a);
    }

    // sumCheck: chi la tong cac phan tu. Kiem tra YEU: hai mang khac nhau ve thanh phan
    // nhung cung tong (vi du mot phan tu bi nhan doi va mot phan tu khac bi mat
    // cung gia tri) se bi bo sot. Dung cho smoke test nhanh.
    // Kiem tra manh hon chay o analyze.py (kiem tra Arrays.hashCode nhat quan qua
    // moi CUTOFF o cung (type, N, dist, rep)).
    public static long sumCheck(int[] a) {
        long h = 0;
        for (int x : a) h += (long) x;
        return h;
    }

    public static long sumCheck(Integer[] a) {
        long h = 0;
        for (Integer x : a) h += (long) x;
        return h;
    }
}
