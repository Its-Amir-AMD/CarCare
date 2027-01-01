package ir.carcare.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

/** List of registered cars with edit / delete actions. */
public class CarsFragment extends Fragment {

    private RecyclerView rvCars;
    private View emptyCars;
    private CarAdapter adapter;
    private final List<Models.Car> items = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_cars, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        rvCars = v.findViewById(R.id.rvCars);
        emptyCars = v.findViewById(R.id.emptyCars);
        rvCars.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new CarAdapter();
        rvCars.setAdapter(adapter);
        ExtendedFloatingActionButton fab = v.findViewById(R.id.fabAddCar);
        fab.setOnClickListener(view -> openSub(new CarFormFragment(), "افزودن خودرو"));
    }

    private void openSub(Fragment f, String title) {
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openSub(f, title);
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        items.clear();
        items.addAll(DbHelper.get(requireContext()).getCars());
        adapter.notifyDataSetChanged();
        boolean empty = items.isEmpty();
        emptyCars.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvCars.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void confirmDelete(Models.Car car) {
        Context ctx = requireContext();
        new MaterialAlertDialogBuilder(ctx)
                .setTitle("حذف خودرو")
                .setMessage("«" + Fmt.carTitle(car) + "» و همه سوابق روغن، سرویس‌ها و یادآورهای مربوط به آن حذف می‌شوند. این کار قابل بازگشت نیست.")
                .setNegativeButton("انصراف", null)
                .setPositiveButton("حذف", (dialog, which) -> {
                    DbHelper db = DbHelper.get(ctx);
                    // Remove invoice images owned by this car's oil records
                    for (Models.OilChange o : db.getOilChanges(car.id)) ImageStore.delete(ctx, o.invoiceImage);
                    ImageStore.delete(ctx, car.imageFile);
                    db.deleteCar(car.id);
                    if (Prefs.selectedCar(ctx) == car.id) Prefs.setSelectedCar(ctx, 0);
                    ReminderScheduler.scheduleNext(ctx);
                    load();
                    Ui.toast(ctx, "خودرو و سوابق آن حذف شد.");
                })
                .show();
    }

    private class CarAdapter extends RecyclerView.Adapter<CarViewHolder> {

        @NonNull
        @Override
        public CarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_car, parent, false);
            return new CarViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull CarViewHolder h, int position) {
            Models.Car car = items.get(position);
            Context ctx = h.itemView.getContext();
            h.tvName.setText(Fmt.carTitle(car));
            String year = car.year > 0 ? "مدل " + Fmt.fa(String.valueOf(car.year)) : "";
            String plate = car.plate.isEmpty() ? "" : "پلاک " + car.plate;
            String meta = Fmt.join(" • ", car.brand + " " + car.model, car.trim, year, plate);
            h.tvMeta.setText(meta.isEmpty() ? "مشخصات تکمیلی ثبت نشده" : meta);
            h.tvOdometer.setText("کارکرد: " + Fmt.distance(ctx, car.odometerKm));

            Models.OilChange oil = DbHelper.get(ctx).latestOil(car.id);
            if (oil == null) {
                Ui.pill(h.tvOil, "روغن: ثبت نشده", R.color.neutral_bg, R.color.text_secondary);
            } else {
                Models.Car current = car;
                int st = ReminderLogic.status(oil.nextDateJalali, oil.nextOdometerKm, JalaliDate.today(),
                        current.odometerKm, oil.remindBeforeDays, oil.remindBeforeKm);
                Ui.pill(h.tvOil, "روغن: " + ReminderLogic.statusLabel(st),
                        ReminderLogic.bgColorRes(st), ReminderLogic.textColorRes(st));
            }

            Bitmap bitmap = ImageStore.load(ctx, car.imageFile, 300);
            if (bitmap != null) {
                h.ivImage.setPadding(0, 0, 0, 0);
                h.ivImage.setImageTintList(null);
                h.ivImage.setImageBitmap(bitmap);
            } else {
                int pad = Ui.dp(ctx, 16);
                h.ivImage.setPadding(pad, pad, pad, pad);
                h.ivImage.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.primary)));
                h.ivImage.setImageResource(R.drawable.ic_car);
            }

            View.OnClickListener edit = view -> openSub(CarFormFragment.newInstance(car.id), "ویرایش خودرو");
            h.itemView.setOnClickListener(edit);
            h.btnEdit.setOnClickListener(edit);
            h.btnDelete.setOnClickListener(view -> confirmDelete(car));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static class CarViewHolder extends RecyclerView.ViewHolder {
        final ShapeableImageView ivImage;
        final TextView tvName, tvMeta, tvOdometer, tvOil;
        final ImageButton btnEdit, btnDelete;

        CarViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.ivCarImage);
            tvName = itemView.findViewById(R.id.tvCarName);
            tvMeta = itemView.findViewById(R.id.tvCarMeta);
            tvOdometer = itemView.findViewById(R.id.tvCarOdometer);
            tvOil = itemView.findViewById(R.id.tvCarOil);
            btnEdit = itemView.findViewById(R.id.btnEditCar);
            btnDelete = itemView.findViewById(R.id.btnDeleteCar);
        }
    }
}
