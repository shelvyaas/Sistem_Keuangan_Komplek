package com.example.apkcompfin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Kumpulan adapter RecyclerView yang dipakai beberapa layar. */
public final class Adapters {
    private Adapters() {}

    // ----------------------------------------------------------- baris umum

    /** Satu baris data untuk layout item_riwayat_transaksi. */
    public static class Row {
        public long id;
        public String judul = "";
        public String sub = "";
        public String nominal = "";
        public int nominalColor = R.color.status_lunas;
        public String badge = "";
        public int badgeBg = R.drawable.bg_btn_sky;
        public String tag = "";
    }

    public interface OnRowClick { void onClick(Row r); }

    public static class RowAdapter extends RecyclerView.Adapter<RowAdapter.VH> {
        private final List<Row> data = new ArrayList<>();
        private final OnRowClick click;

        public RowAdapter(OnRowClick click) { this.click = click; }

        public void submit(List<Row> rows) {
            data.clear();
            data.addAll(rows);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_riwayat_transaksi, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            final Row r = data.get(pos);
            h.judul.setText(r.judul);
            h.sub.setText(r.sub);
            if (r.nominal == null || r.nominal.isEmpty()) {
                h.nominal.setVisibility(View.GONE);
            } else {
                h.nominal.setVisibility(View.VISIBLE);
                h.nominal.setText(r.nominal);
                h.nominal.setTextColor(h.itemView.getContext().getColor(r.nominalColor));
            }
            if (r.badge == null || r.badge.isEmpty()) {
                h.badge.setVisibility(View.GONE);
            } else {
                h.badge.setVisibility(View.VISIBLE);
                h.badge.setText(r.badge);
                h.badge.setBackgroundResource(r.badgeBg);
            }
            h.itemView.setOnClickListener(v -> {
                if (click != null) click.onClick(r);
            });
        }

        @Override
        public int getItemCount() { return data.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView judul, sub, nominal, badge;

            VH(View v) {
                super(v);
                judul = v.findViewById(R.id.tvJudulTransaksi);
                sub = v.findViewById(R.id.tvSubTransaksi);
                nominal = v.findViewById(R.id.tvNominalTransaksi);
                badge = v.findViewById(R.id.tvBadgeStatus);
            }
        }
    }

    // ---------------------------------------------------------------- warga

    public interface OnWargaClick { void onClick(Models.User u); }

    public static class WargaAdapter extends RecyclerView.Adapter<WargaAdapter.VH> {
        private final List<Models.User> data = new ArrayList<>();
        private final OnWargaClick click;

        public WargaAdapter(OnWargaClick click) { this.click = click; }

        public void submit(List<Models.User> rows) {
            data.clear();
            data.addAll(rows);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_warga, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            final Models.User u = data.get(pos);
            h.nama.setText(u.nama);
            h.unit.setText("Blok " + (u.blok.isEmpty() ? "-" : u.blok) + " | No. " + (u.noRumah.isEmpty() ? "-" : u.noRumah));
            h.kontak.setText(u.email + (u.hp.isEmpty() ? "" : " | " + u.hp));
            h.itemView.setOnClickListener(v -> {
                if (click != null) click.onClick(u);
            });
        }

        @Override
        public int getItemCount() { return data.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView nama, unit, kontak;

            VH(View v) {
                super(v);
                nama = v.findViewById(R.id.tvNamaWarga);
                unit = v.findViewById(R.id.tvUnitWarga);
                kontak = v.findViewById(R.id.tvKontakWarga);
            }
        }
    }

    // ------------------------------------------- kartu teks (info / notifikasi)

    public static class Info {
        public long id;
        public String judul = "";
        public String tanggal = "";
        public String isi = "";
    }

    public interface OnInfoClick { void onClick(Info i); }

    public static class InfoAdapter extends RecyclerView.Adapter<InfoAdapter.VH> {
        private final List<Info> data = new ArrayList<>();
        private final OnInfoClick click;

        public InfoAdapter(OnInfoClick click) { this.click = click; }

        public void submit(List<Info> rows) {
            data.clear();
            data.addAll(rows);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup p, int t) {
            return new VH(LayoutInflater.from(p.getContext()).inflate(R.layout.item_pengumuman, p, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            final Info i = data.get(pos);
            h.judul.setText(i.judul);
            h.tanggal.setText(i.tanggal);
            h.isi.setText(i.isi);
            h.itemView.setOnClickListener(v -> {
                if (click != null) click.onClick(i);
            });
        }

        @Override
        public int getItemCount() { return data.size(); }

        static class VH extends RecyclerView.ViewHolder {
            final TextView judul, tanggal, isi;

            VH(View v) {
                super(v);
                judul = v.findViewById(R.id.tvJudulInfo);
                tanggal = v.findViewById(R.id.tvTanggalInfo);
                isi = v.findViewById(R.id.tvIsiInfo);
            }
        }
    }
}
