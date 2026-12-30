import { ACADEMIC_LEVELS, levelText } from "@/lib/labels";
import type { Course } from "@/lib/types";
import { Field, TextArea } from "./form";

export function CourseFields({ course }: { course?: Course }) {
  return (
    <>
      {course && <input type="hidden" name="id" value={course.id} />}
      <Field label="Titre" name="title" required maxLength={255} defaultValue={course?.title} />
      <TextArea label="Description" name="description" maxLength={255} defaultValue={course?.description ?? ""} />
      <Field label="Matière" name="subject" maxLength={255} defaultValue={course?.subject ?? ""} />
      <Field label="Niveau" name="level" maxLength={255} list="levels" defaultValue={course?.level ?? ""} />
      <datalist id="levels">{ACADEMIC_LEVELS.map((level) => <option key={level} value={level}>{levelText(level)}</option>)}</datalist>
    </>
  );
}
