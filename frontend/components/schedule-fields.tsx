import type { Room, Session } from "@/lib/types";
import { Field, Select, TextArea } from "./form";

export function ScheduleFields({ session, rooms }: { session?: Session; rooms: Room[] }) {
  return (
    <>
      <div className="grid grid-cols-2 gap-4 sm:grid-cols-[1.4fr_1fr_1fr]">
        <div className="col-span-2 sm:col-span-1"><Field label="Date" name="date" type="date" required defaultValue={session?.startAt?.slice(0, 10)} /></div>
        <Field label="Début" name="start" type="time" required defaultValue={session?.startAt?.slice(11, 16)} />
        <Field label="Fin" name="end" type="time" required defaultValue={session?.endAt?.slice(11, 16)} />
      </div>
      <Select label="Salle" name="roomId" placeholder="Sans salle (en ligne)" defaultValue={session?.room?.id ?? ""} options={rooms.map((room) => ({ value: room.id, text: `${room.name} (${room.capacity} places)` }))} />
      <Field label="Lien de réunion" name="meetingLink" type="url" maxLength={255} placeholder="https://" defaultValue={session?.meetingLink ?? ""} />
      <TextArea label="Ordre du jour" name="description" maxLength={1000} defaultValue={session?.description ?? ""} />
    </>
  );
}
