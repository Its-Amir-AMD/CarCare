package ir.carcare.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Merged history of oil changes and other services with filters, sorting, details, edit and delete. */
public class HistoryFragment extends Fragment {

    private static final String[] SORT_LABELS = {"جدیدترین اول", "قدیمی‌ترین اول", "بیشترین هزینه", "بیشترین کیلومتر"};

    private TextInputLayout tilCar, tilType, tilSort;
    private MaterialAutoCompleteTextView actCar, actType, actSort;
    private TextView tvSummary, tvEmptyTitle;
    private RecyclerView rv;
    private View emptyHistory;
    private HistoryAdapter adapter;

    private final List<Models.Car> cars = new ArrayList<>(); // index 0 is null = all cars
    private int selectedCarIndex = 0;
    private int selectedTypeIndex = 0;
    private int selectedSortIndex = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        tilCar = v.findViewById(R.id.tilHistCar);
        actCar = v.findViewById(R.id.actHistCar);
        tilType = v.findViewById(R.id.tilHistType);
        actType = v.findViewById(R.id.actHistType);
        tilSort = v.findViewById(R.id.tilHistSort);
        actSort = v.findViewById(R.id.actHistSort);
        tvSummary = v.findViewById(R.id.tvHistorySummary);
        tvEmptyTitle = v.findViewById(R.id.tvEmptyHistoryTitle);
        rv = v.findViewById(R.id.rvHistory);
        emptyHistory = v.findViewById(R.id.emptyHistory);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HistoryAdapter();
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshFilters();
        load();
    }

    private void refreshFilters() {
        Context ctx = requireContext();
        long previousCarId = 0;
        if (selectedCarIndex > 0 && selectedCarIndex < cars.size() && cars.get(selectedCarIndex) != null) {
            previousCarId = cars.get(selectedCarIndex).id;
        }
        cars.clear();
        cars.add(null);
        cars.addAll(DbHelper.get(ctx).getCars());
        selectedCarIndex = 0;
        if (previousCarId != 0) {
            for (int i = 1; i < cars.size(); i++) {
                if (cars.get(i).id == previousCarId) selectedCarIndex = i;
            }
        }
        List<String> carLabels = new ArrayList<>();
        carLabels.add("همه خودروها");
        for (int i = 1; i < cars.size(); i++) carLabels.add(Fmt.carTitle(cars.get(i)));
        Ui.dropdown(ctx, tilCar, actCar, carLabels, selectedCarIndex, pos -> {
            selectedCarIndex = pos;
            load();
        });

        String[] typeLabels = ServiceTypes.filterLabels();
        if (selectedTypeIndex < 0 || selectedTypeIndex >= typeLabels.length) selectedTypeIndex = 0;
        Ui.dropdown(ctx, tilType, actType, java.util.Arrays.asList(typeLabels), selectedTypeIndex, pos -> {
            selectedTypeIndex = pos;
            load();
        });

        if (selectedSortIndex < 0 || selectedSortIndex >= SORT_LABELS.length) selectedSortIndex = 0;
        Ui.dropdown(ctx, tilSort, actSort, java.util.Arrays.asList(SORT_LABELS), selectedSortIndex, pos -> {
            selectedSortIndex = pos;
            load();
        });
    }

    private long selectedCarId() {
        if (selectedCarIndex > 0 && selectedCarIndex < cars.size() && cars.get(selectedCarIndex) != null) {
            return cars.get(selectedCarIndex).id;
        }
        return 0;
    }

    private Models.Car carById(long id) {
        for (int i = 1; i < cars.size(); i++) if (cars.get(i) != null && cars.get(i).id == id) return cars.get(i);
        return null;
    }

    private void load() {
        Context ctx = getContext();
        if (ctx == null) return;
        DbHelper db = DbHelper.get(ctx);
        long carId = selectedCarId();
        String typeKey = ServiceTypes.filterKey(selectedTypeIndex);
        List<Models.HistoryItem> items = new ArrayList<>(db.getHistory(carId, typeKey));
        switch (selectedSortIndex) {
            case 1: // oldest first
                Collections.sort(items, (a, b) -> {
                    int d = Integer.compare(a.dateJalali, b.dateJalali);
                    if (d != 0) return d;
                    return Long.compare(a.id, b.id);
                });
                break;
            case 2: // highest cost
                Collections.sort(items, (a, b) -> Double.compare(b.cost, a.cost));
                break;
            case 3: // highest odometer
                Collections.sort(items, (a, b) -> Double.compare(b.odometerKm, a.odometerKm));
                break;
            default:
                // getHistory() already returns newest first
                break;
        }
        adapter.submit(items);
        boolean empty = items.isEmpty();
        emptyHistory.setVisibility(empty ? View.VISIBLE : View.GONE);
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            boolean hasAnything = !db.getHistory(carId, null).isEmpty();
            tvEmptyTitle.setText(hasAnything ? "نتیجه‌ای برای این فیلتر پیدا نشد" : "سرویسی ثبت نشده است");
            tvSummary.setText(hasAnything ? "با تغییر فیلترها، سوابق بیشتری نمایش داده می‌شود." : "تعداد: ۰");
        } else {
            double sum = 0;
            for (Models.HistoryItem h : items) sum += h.cost;
            tvSummary.setText("تعداد: " + Fmt.fa(String.valueOf(items.size())) + " • مجموع هزینه: " + Fmt.money(ctx, sum));
        }
    }

    private void confirmDelete(Models.HistoryItem item) {
        Context ctx = requireContext();
        String name = item.title + " (" + JalaliDate.formatLong(item.dateJalali) + ")";
        new MaterialAlertDialogBuilder(ctx)
                .setTitle("حذف سابقه")
                .setMessage("«" + name + "» برای همیشه حذف می‌شود. این کار قابل بازگشت نیست.")
                .setNegativeButton("انصراف", null)
                .setPositiveButton("حذف", (dialog, which) -> {
                    DbHelper db = DbHelper.get(ctx);
                    if ("oil".equals(item.source)) {
                        Models.OilChange oil = db.getOil(item.id);
                        if (oil != null) ImageStore.delete(ctx, oil.invoiceImage);
                        db.deleteOil(item.id);
                    } else {
                        db.deleteService(item.id);
                    }
                    ReminderScheduler.scheduleNext(ctx);
                    load();
                    Ui.toast(ctx, "سابقه حذف شد.");
                })
                .show();
    }

    private void showDetails(Models.HistoryItem item) {
        Context ctx = requireContext();
        DbHelper db = DbHelper.get(ctx);
        Models.Car car = carById(item.carId);
        StringBuilder sb = new StringBuilder();
        String invoice = "";
        if ("oil".equals(item.source)) {
            Models.OilChange o = db.getOil(item.id);
            if (o == null) {
                Ui.toast(ctx, "این سابقه دیگر وجود ندارد.");
                load();
                return;
            }
            car = db.getCar(o.carId);
            invoice = o.invoiceImage;
            add(sb, "نوع سرویس", "تعویض روغن موتور");
            add(sb, "خودرو", car == null ? "—" : Fmt.carTitle(car));
            add(sb, "تاریخ", JalaliDate.formatLong(o.dateJalali));
            add(sb, "کیلومتر", Fmt.distance(ctx, o.odometerKm));
            add(sb, "برند روغن", o.oilBrand);
            add(sb, "نام و مدل روغن", o.oilName);
            add(sb, "گرانروی", o.viscosity);
            add(sb, "استاندارد", o.standard);
            add(sb, "مقدار روغن", Fmt.num(o.oilLiters) + " لیتر");
            add(sb, "فیلتر روغن", o.filterChanged ? "تعویض شده" + (o.filterBrand.isEmpty() ? "" : " — " + o.filterBrand) : "تعویض نشده");
            add(sb, "هزینه روغن", Fmt.money(ctx, o.oilCost));
            if (o.filterChanged) add(sb, "هزینه فیلتر", Fmt.money(ctx, o.filterCost));
            add(sb, "اجرت تعویض", Fmt.money(ctx, o.laborCost));
            add(sb, "مجموع هزینه", Fmt.money(ctx, o.totalCost()));
            add(sb, "تعمیرگاه", o.workshop);
            add(sb, "فاصله سرویس", intervalSummary(ctx, o.intervalKm, o.intervalMonths));
            add(sb, "موعد بعدی", (o.nextDateJalali <= 0 && o.nextOdometerKm <= 0) ? "تعیین نشده" : ReminderLogic.dueSummary(ctx, o.nextDateJalali, o.nextOdometerKm));
            add(sb, "یادآوری", reminderSummary(ctx, o.remindEnabled, o.remindBeforeDays, o.remindBeforeKm));
            add(sb, "توضیحات", o.notes);
        } else {
            Models.ServiceRecord s = db.getService(item.id);
            if (s == null) {
                Ui.toast(ctx, "این سابقه دیگر وجود ندارد.");
                load();
                return;
            }
            car = db.getCar(s.carId);
            add(sb, "نوع سرویس", s.title());
            add(sb, "خودرو", car == null ? "—" : Fmt.carTitle(car));
            add(sb, "تاریخ", JalaliDate.formatLong(s.dateJalali));
            add(sb, "کیلومتر", Fmt.distance(ctx, s.odometerKm));
            add(sb, "هزینه سرویس", Fmt.money(ctx, s.cost));
            add(sb, "فاصله سرویس", intervalSummary(ctx, s.intervalKm, s.intervalMonths));
            add(sb, "موعد بعدی", (s.nextDateJalali <= 0 && s.nextOdometerKm <= 0) ? "تعیین نشده" : ReminderLogic.dueSummary(ctx, s.nextDateJalali, s.nextOdometerKm));
            add(sb, "یادآوری", reminderSummary(ctx, s.remindEnabled, s.remindBeforeDays, s.remindBeforeKm));
            add(sb, "توضیحات", s.notes);
        }

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(LinearLayout.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(ctx, 20);
        box.setPadding(pad, Ui.dp(ctx, 8), pad, pad);
        TextView tv = new TextView(ctx);
        tv.setText(sb.toString());
        tv.setTextColor(ctx.getColor(R.color.text_primary));
        tv.setTextSize(14);
        tv.setLineSpacing(0, 1.3f);
        tv.setTextDirection(View.TEXT_DIRECTION_RTL);
        box.addView(tv);
        Bitmap invoiceBitmap = ImageStore.load(ctx, invoice, 1000);
        if (invoiceBitmap != null) {
            TextView label = new TextView(ctx);
            label.setText("تصویر فاکتور:");
            label.setTextColor(ctx.getColor(R.color.text_secondary));
            label.setTextSize(13);
            label.setPadding(0, Ui.dp(ctx, 14), 0, Ui.dp(ctx, 6));
            box.addView(label);
            ImageView iv = new ImageView(ctx);
            iv.setAdjustViewBounds(true);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setImageBitmap(invoiceBitmap);
            iv.setContentDescription("تصویر فاکتور تعویض روغن");
            box.addView(iv);
        }
        scroll.addView(box);
        new MaterialAlertDialogBuilder(ctx)
                .setTitle("جزئیات سرویس")
                .setView(scroll)
                .setPositiveButton("بستن", null)
                .show();
    }

    private static void add(StringBuilder sb, String label, String value) {
        if (value == null || value.trim().isEmpty()) return;
        if (sb.length() > 0) sb.append("\n");
        sb.append(label).append(": ").append(value.trim());
    }

    private static String intervalSummary(Context ctx, double km, int months) {
        String kmPart = km > 0 ? Fmt.distance(ctx, km) : "";
        String monthPart = months > 0 ? Fmt.fa(String.valueOf(months)) + " ماه" : "";
        String s = Fmt.join(" • ", kmPart, monthPart);
        return s.isEmpty() ? "تعیین نشده" : s;
    }

    private static String reminderSummary(Context ctx, boolean enabled, int days, double beforeKm) {
        if (!enabled) return "غیرفعال";
        return "فعال (قبل از " + Fmt.fa(String.valueOf(days)) + " روز و " + Fmt.distance(ctx, beforeKm) + ")";
    }

    private class HistoryAdapter extends RecyclerView.Adapter<HistoryVH> {
        private final List<Models.HistoryItem> items = new ArrayList<>();

        void submit(List<Models.HistoryItem> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public HistoryVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new HistoryVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull HistoryVH h, int position) {
            Models.HistoryItem item = items.get(position);
            Context ctx = h.itemView.getContext();
            Models.Car car = carById(item.carId);
            h.tvTitle.setText(item.title);
            h.tvCar.setText(car == null ? "خودرو" : Fmt.carTitle(car));
            h.tvMeta.setText(JalaliDate.formatLong(item.dateJalali) + " • " + Fmt.distance(ctx, item.odometerKm));
            h.tvCost.setText(Fmt.money(ctx, item.cost));
            h.ivIcon.setImageResource(ServiceTypes.OIL.equals(item.typeKey) ? R.drawable.ic_oil : R.drawable.ic_service);
            if (TextUtils.isEmpty(item.notes)) {
                h.tvNotes.setVisibility(View.GONE);
            } else {
                h.tvNotes.setVisibility(View.VISIBLE);
                h.tvNotes.setText("یادداشت: " + item.notes);
            }
            h.btnDetails.setOnClickListener(v -> showDetails(item));
            h.btnEdit.setOnClickListener(v -> {
                if (getActivity() == null) return;
                MainActivity act = (MainActivity) getActivity();
                if ("oil".equals(item.source)) {
                    act.openSub(OilFormFragment.newInstance(item.carId, item.id), "ویرایش تعویض روغن");
                } else {
                    act.openSub(ServiceFormFragment.newInstance(item.carId, item.id), "ویرایش سرویس");
                }
            });
            h.btnDelete.setOnClickListener(v -> confirmDelete(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static class HistoryVH extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle, tvCar, tvMeta, tvCost, tvNotes;
        final MaterialButton btnDetails, btnEdit, btnDelete;

        HistoryVH(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivHistIcon);
            tvTitle = itemView.findViewById(R.id.tvHistTitle);
            tvCar = itemView.findViewById(R.id.tvHistCar);
            tvMeta = itemView.findViewById(R.id.tvHistMeta);
            tvCost = itemView.findViewById(R.id.tvHistCost);
            tvNotes = itemView.findViewById(R.id.tvHistNotes);
            btnDetails = itemView.findViewById(R.id.btnHistDetails);
            btnEdit = itemView.findViewById(R.id.btnHistEdit);
            btnDelete = itemView.findViewById(R.id.btnHistDelete);
        }
    }
}
