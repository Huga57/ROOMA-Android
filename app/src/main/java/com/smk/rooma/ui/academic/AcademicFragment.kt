package com.smk.rooma.ui.academic

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.smk.rooma.Session
import com.smk.rooma.data.ClassProgress
import com.smk.rooma.data.Repo
import com.smk.rooma.data.SchoolClass
import com.smk.rooma.data.ScoreRow
import com.smk.rooma.data.Subject
import com.smk.rooma.data.SubjectProgress
import com.smk.rooma.data.User
import com.smk.rooma.databinding.FragmentAcademicBinding
import com.smk.rooma.databinding.ItemScoreBinding
import com.smk.rooma.databinding.ItemStudentProgressBinding
import com.smk.rooma.databinding.ItemSubjectProgressBinding
import com.smk.rooma.ui.Dialogs
import com.smk.rooma.ui.styleGradeBadge
import com.smk.rooma.ui.toast
import com.smk.rooma.util.Formats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class AcademicFragment : Fragment() {

    private var _binding: FragmentAcademicBinding? = null
    private val binding get() = _binding!!

    private var user: User? = null
    private var classes: List<SchoolClass> = emptyList()
    private var selectedClassId: Long? = null
    private var latestStudents: List<ClassProgress> = emptyList()
    private var latestSubjects: List<Subject> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAcademicBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val current = Repo.user(context, Session.userId(context)) ?: return@launch
            user = current

            if (current.role == "student") {
                binding.studentSection.visibility = View.VISIBLE
                binding.staffSection.visibility = View.GONE
                observeStudent(current)
            } else {
                binding.studentSection.visibility = View.GONE
                binding.staffSection.visibility = View.VISIBLE
                observeStaff(current)
            }
        }
    }

    /* ----------------------------- Siswa ----------------------------- */

    private fun observeStudent(current: User) {
        val context = requireContext()
        val dao = Repo.db(context).academicDao()

        binding.studentName.text = current.name
        binding.studentMeta.text = current.identifier.ifBlank { "Siswa" }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeSubjectProgress(current.id).collect { renderSubjects(it) }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeScores(current.id).collect { renderScores(it) }
            }
        }
    }

    private fun renderSubjects(items: List<SubjectProgress>) {
        binding.subjectContainer.removeAllViews()

        if (items.isEmpty()) {
            binding.subjectContainer.addView(simpleText("Belum ada nilai. Nilai akan muncul setelah guru menginput penilaian."))
            binding.studentAverage.text = "-"
            styleGradeBadge(binding.studentGrade, null)
            return
        }

        val overall = items.mapNotNull { it.average }.average()
        binding.studentAverage.text = Math.round(overall).toString()
        styleGradeBadge(binding.studentGrade, overall)

        items.forEach { item ->
            val row = ItemSubjectProgressBinding.inflate(layoutInflater, binding.subjectContainer, false)
            val average = item.average ?: 0.0
            row.subjectName.text = item.subjectName
            row.subjectAverage.text = String.format(Locale.US, "%.1f", average).replace(".", ",")
            row.subjectProgress.progress = average.toInt()
            row.subjectMeta.text = "${item.totalScores} penilaian • ${item.teacherName ?: "Guru"}"
            binding.subjectContainer.addView(row.root)
        }
    }

    private fun renderScores(items: List<ScoreRow>) {
        binding.scoreContainer.removeAllViews()
        if (items.isEmpty()) {
            binding.scoreContainer.addView(simpleText("Belum ada riwayat penilaian."))
            return
        }

        items.forEach { item ->
            val row = ItemScoreBinding.inflate(layoutInflater, binding.scoreContainer, false)
            row.scoreTitle.text = item.score.title
            row.scoreMeta.text = "${item.subjectName} • ${Formats.dateShort(item.score.date)}"
            row.scoreValue.text = "${item.score.score.toInt()}/${item.score.maxScore.toInt()}"
            binding.scoreContainer.addView(row.root)
        }
    }

    /* ----------------------------- Guru / Admin ----------------------------- */

    private fun observeStaff(current: User) {
        val context = requireContext()
        val db = Repo.db(context)

        viewLifecycleOwner.lifecycleScope.launch {
            classes = db.userDao().classes()
            if (classes.isEmpty()) return@launch

            selectedClassId = classes.first().id
            binding.classDropdown.setAdapter(
                ArrayAdapter(context, android.R.layout.simple_list_item_1, classes.map { it.name })
            )
            binding.classDropdown.setText(classes.first().name, false)
            binding.classDropdown.setOnItemClickListener { _, _, position, _ ->
                selectedClassId = classes[position].id
                observeClass(current, classes[position].id)
            }

            observeClass(current, classes.first().id)

            binding.inputScoreButton.setOnClickListener { openScoreForm(current) }

            // Daftar mata pelajaran untuk form input nilai (collect berjalan terus).
            val subjectFlow = if (current.role == "teacher") {
                db.academicDao().observeSubjectsByTeacher(current.id)
            } else {
                db.academicDao().observeSubjects()
            }
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                subjectFlow.collect { latestSubjects = it }
            }
        }
    }

    private fun observeClass(current: User, classId: Long) {
        val context = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                Repo.db(context).academicDao().observeClassProgress(classId).collect { students ->
                    latestStudents = students
                    renderStudents(students, classes.firstOrNull { it.id == classId }?.name ?: "")
                }
            }
        }
    }

    private fun renderStudents(students: List<ClassProgress>, className: String) {
        binding.studentContainer.removeAllViews()

        val averages = students.mapNotNull { it.average }
        val classAverage = if (averages.isEmpty()) null else averages.average()
        binding.classInfo.text = buildString {
            append(className)
            append(" • ${students.size} siswa")
            append(" • rata-rata ${if (classAverage == null) "-" else Math.round(classAverage)}")
        }

        if (students.isEmpty()) {
            binding.studentContainer.addView(simpleText("Belum ada siswa di kelas ini."))
            return
        }

        students.forEach { student ->
            val row = ItemStudentProgressBinding.inflate(layoutInflater, binding.studentContainer, false)
            row.studentInitials.text = Formats.initials(student.studentName)
            row.studentName.text = student.studentName
            row.studentMeta.text = "${student.identifier.ifBlank { "-" }} • ${student.scoreCount} penilaian"
            row.studentAverage.text = if (student.average == null) "-" else Math.round(student.average).toString()
            styleGradeBadge(row.studentGrade, student.average)
            binding.studentContainer.addView(row.root)
        }
    }

    private fun openScoreForm(current: User) {
        val classId = selectedClassId ?: return
        val context = requireContext()

        viewLifecycleOwner.lifecycleScope.launch {
            val students = Repo.db(context).userDao().observeStudents(classId).first()
            if (students.isEmpty()) {
                toast(context, "Belum ada siswa di kelas ini.")
                return@launch
            }
            if (latestSubjects.isEmpty()) {
                toast(context, "Belum ada mata pelajaran.")
                return@launch
            }

            Dialogs.scoreForm(context, latestSubjects, students, null) { score ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = Repo.saveScore(context, score, true, current)
                    toast(context, result.message)
                }
            }
        }
    }

    private fun simpleText(text: String): View {
        val tv = android.widget.TextView(requireContext())
        tv.text = text
        tv.textSize = 12f
        tv.setTextColor(requireContext().getColor(com.smk.rooma.R.color.rooma_muted))
        tv.setPadding(4, 12, 4, 12)
        return tv
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
