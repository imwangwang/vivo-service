package com.android.timezone.location.storage.tzs2range;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/* loaded from: classes.dex */
public final class BankedTzIdSets {
    private final List<Bank> mBanks;
    private final List<String> mStringsByIndex;

    private BankedTzIdSets(List<String> stringsByIndex, List<Bank> banks) {
        this.mStringsByIndex = Collections.unmodifiableList(new ArrayList(stringsByIndex));
        this.mBanks = Collections.unmodifiableList(new ArrayList(banks));
    }

    public Bank getBank(int bankId) {
        return this.mBanks.get(bankId);
    }

    public int getBankCount() {
        return this.mBanks.size();
    }

    public List<String> getStringsByIndex() {
        return this.mStringsByIndex;
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BankedTzIdSets that = (BankedTzIdSets) o;
        if (this.mStringsByIndex.equals(that.mStringsByIndex) && this.mBanks.equals(that.mBanks)) {
            return true;
        }
        return false;
    }

    public int hashCode() {
        return Objects.hash(this.mStringsByIndex, this.mBanks);
    }

    public String toString() {
        return "BankedTzIdSets{mStringsByIndex=" + this.mStringsByIndex + ", mBanks=" + this.mBanks + '}';
    }

    public static class Builder {
        private final List<String> mStringsByIndex = new ArrayList();
        private final List<BankBuilder> mBankBuilders = new ArrayList();
        private int mNextBankId = 0;

        public Builder setStringsByIndex(List<String> stringsByIndex) {
            if (!this.mStringsByIndex.isEmpty()) {
                throw new IllegalStateException("stringsByIndex is already set");
            }
            this.mStringsByIndex.addAll(stringsByIndex);
            return this;
        }

        public BankBuilder newBank() {
            int i = this.mNextBankId;
            this.mNextBankId = i + 1;
            BankBuilder bankBuilder = new BankBuilder(i);
            this.mBankBuilders.add(bankBuilder);
            return bankBuilder;
        }

        public BankedTzIdSets build() {
            List<Bank> banks = new ArrayList<>(this.mBankBuilders.size());
            for (BankBuilder bankBuilder : this.mBankBuilders) {
                banks.add(bankBuilder.build());
            }
            return new BankedTzIdSets(this.mStringsByIndex, banks);
        }

        public final class BankBuilder {
            private final int mId;
            private final List<TzIdSet> mTzIdSets = new ArrayList();

            BankBuilder(int id) {
                this.mId = id;
            }

            public BankBuilder addTzIdSet(List<Integer> stringIds) {
                List<String> strings = new ArrayList<>(stringIds.size());
                Iterator<Integer> it = stringIds.iterator();
                while (it.hasNext()) {
                    int stringId = it.next().intValue();
                    String string = (String) Builder.this.mStringsByIndex.get(stringId);
                    strings.add(string);
                }
                TzIdSet tzIdSet = new TzIdSet(stringIds, strings);
                this.mTzIdSets.add(tzIdSet);
                return this;
            }

            public Bank build() {
                return new Bank(this.mId, this.mTzIdSets);
            }
        }
    }

    public static class Bank {
        private final int mId;
        private final List<TzIdSet> mTzIdSets;

        Bank(int id, List<TzIdSet> tzIdSets) {
            this.mId = id;
            this.mTzIdSets = Collections.unmodifiableList(new ArrayList(tzIdSets));
        }

        public int getId() {
            return this.mId;
        }

        public TzIdSet getTzIdSet(int index) {
            return this.mTzIdSets.get(index);
        }

        public int getTzIdSetCount() {
            return this.mTzIdSets.size();
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            Bank bank = (Bank) o;
            if (this.mId == bank.mId && this.mTzIdSets.equals(bank.mTzIdSets)) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(Integer.valueOf(this.mId), this.mTzIdSets);
        }

        public String toString() {
            return "Bank{mId=" + this.mId + ", mTzIdSets=" + this.mTzIdSets + '}';
        }
    }

    public static class TzIdSet {
        private final List<Integer> mStringIds;
        private final List<String> mStrings;

        TzIdSet(List<Integer> stringIds, List<String> strings) {
            this.mStringIds = Collections.unmodifiableList(new ArrayList(stringIds));
            this.mStrings = Collections.unmodifiableList(new ArrayList(strings));
        }

        public List<Integer> getStringIds() {
            return this.mStringIds;
        }

        public List<String> getTzIds() {
            return this.mStrings;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            TzIdSet tzIdSet = (TzIdSet) o;
            if (this.mStringIds.equals(tzIdSet.mStringIds) && this.mStrings.equals(tzIdSet.mStrings)) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(this.mStringIds, this.mStrings);
        }
    }
}
