package vendor.vivoservices.x.com.google.common.geometry;

/* loaded from: classes2.dex */
public class MutableInteger {
    private Integer cachedIntegerValue = null;
    private int value;

    public MutableInteger(int i) {
        this.value = i;
    }

    public int intValue() {
        return this.value;
    }

    public Integer integerValue() {
        if (this.cachedIntegerValue == null) {
            this.cachedIntegerValue = Integer.valueOf(intValue());
        }
        return this.cachedIntegerValue;
    }

    public boolean equals(Object o) {
        return (o instanceof MutableInteger) && ((MutableInteger) o).value == this.value;
    }

    public int hashCode() {
        return integerValue().hashCode();
    }

    public void setValue(int value) {
        this.value = value;
        this.cachedIntegerValue = null;
    }

    public void increment() {
        add(1);
    }

    public void add(int amount) {
        setValue(this.value + amount);
    }

    public void decrement() {
        subtract(1);
    }

    public void subtract(int amount) {
        add(amount * (-1));
    }

    public String toString() {
        return String.valueOf(this.value);
    }
}
