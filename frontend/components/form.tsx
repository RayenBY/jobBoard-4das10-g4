"use client";

import { LoaderCircle, X } from "lucide-react";
import { createContext, startTransition, useActionState, useContext, useEffect, useId, useRef, useState } from "react";
import type { FormState } from "@/lib/actions/run";
import { type ButtonStyle, buttonStyles } from "./ui";

const ToastContext = createContext<(message: string) => void>(() => {});
const ModalContext = createContext<() => void>(() => {});
const FormContext = createContext<{ pending: boolean; fields: Record<string, string> }>({ pending: false, fields: {} });

/** Short confirmation at the bottom of the screen. It never takes the focus. */
export function Toasts({ children }: { children: React.ReactNode }) {
  const [message, setMessage] = useState("");
  useEffect(() => {
    if (!message) return;
    const timer = setTimeout(() => setMessage(""), 4500);
    return () => clearTimeout(timer);
  }, [message]);
  return (
    <ToastContext value={setMessage}>
      {children}
      <div aria-live="polite" className="pointer-events-none fixed inset-x-4 bottom-6 z-50 flex justify-center">
        {message && <p className="toast rounded-control bg-ink px-5 py-3 font-semibold text-white shadow-raised">{message}</p>}
      </div>
    </ToastContext>
  );
}

type Action = (state: FormState, data: FormData) => Promise<FormState>;

/** A form linked to a server action: waiting state, errors next to the fields, confirmation. */
export function ActionForm({ action, children, className, keep = false }: {
  action: Action; children: React.ReactNode; className?: string; keep?: boolean;
}) {
  const toast = useContext(ToastContext);
  const closeModal = useContext(ModalContext);
  const form = useRef<HTMLFormElement>(null);
  const [state, dispatch, pending] = useActionState(async (previous: FormState, data: FormData) => {
    const next = await action(previous, data);
    if (next?.ok) {
      toast(next.message ?? "C'est enregistré.");
      if (!keep) form.current?.reset();
      closeModal();
    }
    return next;
  }, null);
  const failed = state !== null && !state.ok;

  useEffect(() => {
    if (failed) form.current?.querySelector<HTMLElement>("[aria-invalid=true]")?.focus();
  }, [failed, state]);

  return (
    <FormContext value={{ pending, fields: state?.fields ?? {} }}>
      <form
        ref={form}
        className={className}
        onSubmit={(event) => {
          event.preventDefault(); // keeps what was typed when the server refuses it
          const submitter = (event.nativeEvent as SubmitEvent).submitter;
          const data = new FormData(event.currentTarget, submitter);
          startTransition(() => dispatch(data));
        }}
      >
        {children}
        {failed && <p role="alert" className="mt-3 rounded-control bg-danger-soft px-4 py-3 text-[15px] font-medium text-danger">{state.message}</p>}
      </form>
    </FormContext>
  );
}

export function Submit({ children, look = "primary", name, value, label }: {
  children: React.ReactNode; look?: ButtonStyle; name?: string; value?: string; label?: string;
}) {
  const { pending } = useContext(FormContext);
  return (
    <button type="submit" name={name} value={value} aria-label={label} disabled={pending} className={buttonStyles[look]}>
      {pending && <LoaderCircle className="size-4 animate-spin" aria-hidden="true" />}
      {children}
    </button>
  );
}

type FieldProps = { label: string; name: string; hint?: string };

function FieldShell({ label, name, hint, required, children }: FieldProps & {
  required?: boolean; children: (props: { id: string; name: string; "aria-invalid": boolean; "aria-describedby"?: string }) => React.ReactNode;
}) {
  const id = useId();
  const error = useContext(FormContext).fields[name];
  const help = error ?? hint;
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-[15px] font-semibold">
        {label}
        {required && <span className="text-danger" aria-hidden="true"> *</span>}
      </label>
      {children({ id, name, "aria-invalid": Boolean(error), "aria-describedby": help ? `${id}-help` : undefined })}
      {help && <p id={`${id}-help`} className={`text-[14px] ${error ? "font-medium text-danger" : "text-soft"}`}>{help}</p>}
    </div>
  );
}

export function Field({ label, name, hint, ...input }: FieldProps & React.ComponentProps<"input">) {
  return <FieldShell label={label} name={name} hint={hint} required={input.required}>{(props) => <input className="control" {...input} {...props} />}</FieldShell>;
}

export function TextArea({ label, name, hint, ...input }: FieldProps & React.ComponentProps<"textarea">) {
  return <FieldShell label={label} name={name} hint={hint} required={input.required}>{(props) => <textarea className="control" {...input} {...props} />}</FieldShell>;
}

export function Select({ label, name, hint, options, placeholder, ...select }: FieldProps & React.ComponentProps<"select"> & {
  options: { value: string | number; text: string }[]; placeholder?: string;
}) {
  return (
    <FieldShell label={label} name={name} hint={hint} required={select.required}>
      {(props) => (
        <select className="control" {...select} {...props}>
          {placeholder !== undefined && <option value="">{placeholder}</option>}
          {options.map((option) => <option key={option.value} value={option.value}>{option.text}</option>)}
        </select>
      )}
    </FieldShell>
  );
}

/** A button that opens a window. Escape and the cross close it, and so does a form that succeeds. */
export function Modal({ button, look = "secondary", title, children, label }: {
  button: React.ReactNode; look?: ButtonStyle; title: string; children: React.ReactNode; label?: string;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const [open, setOpen] = useState(false);
  useEffect(() => {
    if (open) dialog.current?.showModal();
  }, [open]);
  return (
    <>
      <button type="button" aria-label={label} className={buttonStyles[look]} onClick={() => setOpen(true)}>{button}</button>
      {open && (
        <dialog ref={dialog} aria-labelledby={titleId} onClose={() => setOpen(false)} className="w-[min(36rem,calc(100vw-2rem))] rounded-card bg-surface p-6 text-ink shadow-raised">
          <div className="mb-5 flex items-start justify-between gap-4">
            <h2 id={titleId} className="text-xl font-bold">{title}</h2>
            <button type="button" aria-label="Fermer" onClick={() => dialog.current?.close()} className="-m-2 grid size-11 place-items-center rounded-control text-soft hover:bg-sunken hover:text-ink">
              <X className="size-5" aria-hidden="true" />
            </button>
          </div>
          <ModalContext value={() => dialog.current?.close()}>{children}</ModalContext>
        </dialog>
      )}
    </>
  );
}

/** Asks before an action that cannot be undone. */
export function Confirm({ action, id, button, title, text, confirm, label, look = "ghost", danger = true }: {
  action: Action; id: number; button: React.ReactNode; title: string; text: string; confirm: string; label?: string; look?: ButtonStyle; danger?: boolean;
}) {
  return (
    <Modal button={button} look={look} title={title} label={label}>
      <ActionForm action={action}>
        <input type="hidden" name="id" value={id} />
        <p className="mb-6 text-soft">{text}</p>
        <Submit look={danger ? "danger" : "primary"}>{confirm}</Submit>
      </ActionForm>
    </Modal>
  );
}
