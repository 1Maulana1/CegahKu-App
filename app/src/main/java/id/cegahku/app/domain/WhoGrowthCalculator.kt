package id.cegahku.app.domain

import id.cegahku.app.data.model.Gender
import id.cegahku.app.data.model.GrowthRecord

/** Dipakai untuk memilih saran dan pose maskot. Tidak ditampilkan sebagai vonis ke pasien. */
enum class GrowthStatus { SesuaiUmur, PerluDipantau, PerluPerhatian }

/**
 * Menghitung z-score panjang/tinggi badan menurut umur, 0-60 bulan.
 *
 * Median dan SD disalin dari tabel z-score length/height-for-age WHO Child Growth Standards.
 * Usia 0-23 bulan memakai panjang badan (diukur telentang), 24-60 bulan memakai tinggi badan (berdiri).
 */
object WhoGrowthCalculator {

    private val boysMedian = doubleArrayOf(
        49.8842, 54.7244, 58.4249, 61.4292, 63.8860, 65.9026, 67.6236, 69.1645,
        70.5994, 71.9687, 73.2812, 74.5388, 75.7488, 76.9186, 78.0497, 79.1458,
        80.2113, 81.2487, 82.2587, 83.2418, 84.1996, 85.1348, 86.0477, 86.9410,
        87.1161, 87.9720, 88.8065, 89.6197, 90.4120, 91.1828, 91.9327, 92.6631,
        93.3753, 94.0711, 94.7532, 95.4236, 96.0835, 96.7337, 97.3749, 98.0073,
        98.6310, 99.2459, 99.8515, 100.4485, 101.0374, 101.6186, 102.1933, 102.7625,
        103.3273, 103.8886, 104.4473, 105.0041, 105.5596, 106.1138, 106.6668, 107.2188,
        107.7697, 108.3198, 108.8689, 109.4170, 109.9638,
    )

    private val boysSd = doubleArrayOf(
        1.8931, 1.9465, 2.0005, 2.0444, 2.0808, 2.1115, 2.1403, 2.1711,
        2.2055, 2.2433, 2.2849, 2.3293, 2.3762, 2.4260, 2.4773, 2.5303,
        2.5844, 2.6406, 2.6973, 2.7553, 2.8140, 2.8742, 2.9342, 2.9951,
        3.0551, 3.1160, 3.1757, 3.2353, 3.2928, 3.3501, 3.4052, 3.4591,
        3.5118, 3.5625, 3.6120, 3.6604, 3.7069, 3.7523, 3.7976, 3.8409,
        3.8831, 3.9242, 3.9651, 4.0039, 4.0435, 4.0810, 4.1194, 4.1567,
        4.1941, 4.2314, 4.2677, 4.3052, 4.3417, 4.3783, 4.4149, 4.4517,
        4.4886, 4.5245, 4.5616, 4.5977, 4.6339,
    )

    private val girlsMedian = doubleArrayOf(
        49.1477, 53.6872, 57.0673, 59.8029, 62.0899, 64.0301, 65.7311, 67.2873,
        68.7498, 70.1435, 71.4818, 72.7710, 74.0150, 75.2176, 76.3817, 77.5099,
        78.6055, 79.6710, 80.7079, 81.7182, 82.7036, 83.6654, 84.6040, 85.5202,
        85.7153, 86.5904, 87.4462, 88.2830, 89.1004, 89.8991, 90.6797, 91.4430,
        92.1906, 92.9239, 93.6444, 94.3533, 95.0515, 95.7399, 96.4187, 97.0885,
        97.7493, 98.4015, 99.0448, 99.6795, 100.3058, 100.9238, 101.5337, 102.1360,
        102.7312, 103.3197, 103.9021, 104.4786, 105.0494, 105.6148, 106.1748, 106.7295,
        107.2788, 107.8227, 108.3613, 108.8948, 109.4233,
    )

    private val girlsSd = doubleArrayOf(
        1.8627, 1.9542, 2.0362, 2.1051, 2.1645, 2.2174, 2.2664, 2.3154,
        2.3650, 2.4157, 2.4676, 2.5208, 2.5750, 2.6296, 2.6841, 2.7392,
        2.7944, 2.8490, 2.9039, 2.9582, 3.0129, 3.0672, 3.1202, 3.1737,
        3.2267, 3.2783, 3.3300, 3.3812, 3.4313, 3.4809, 3.5302, 3.5782,
        3.6259, 3.6724, 3.7186, 3.7638, 3.8078, 3.8526, 3.8963, 3.9389,
        3.9813, 4.0236, 4.0658, 4.1068, 4.1476, 4.1883, 4.2279, 4.2683,
        4.3075, 4.3456, 4.3847, 4.4226, 4.4604, 4.4981, 4.5358, 4.5734,
        4.6108, 4.6472, 4.6834, 4.7195, 4.7566,
    )

    /** Tidak dibulatkan: pembulatan sebelum klasifikasi menggeser anak yang dekat batas. */
    fun heightForAgeZ(gender: Gender, ageMonths: Int, heightCm: Double): Double {
        val median = if (gender == Gender.LakiLaki) boysMedian else girlsMedian
        val sd = if (gender == Gender.LakiLaki) boysSd else girlsSd
        val month = ageMonths.coerceIn(0, median.lastIndex)
        return (heightCm - median[month]) / sd[month]
    }

    /** Batas aplikasi: di bawah -2 SD = stunting (perlu perhatian), -2 sampai -1 = dipantau. */
    fun status(z: Double): GrowthStatus = when {
        z < -2.0 -> GrowthStatus.PerluPerhatian
        z < -1.0 -> GrowthStatus.PerluDipantau
        else -> GrowthStatus.SesuaiUmur
    }

    /** Peringatan jika z-score turun dua bulan berturut-turut. */
    fun isSlowing(records: List<GrowthRecord>): Boolean {
        if (records.size < 3) return false
        val (a, b, c) = records.takeLast(3).map { it.zHeightForAge }
        return b < a && c < b
    }
}
