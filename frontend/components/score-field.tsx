const SCORES = ["Très mauvais", "Mauvais", "Moyen", "Bon", "Très bon"];

export function ScoreField() {
  return (
    <fieldset>
      <legend className="mb-2 text-[15px] font-semibold">Votre note<span className="text-danger" aria-hidden="true"> *</span></legend>
      <div className="grid grid-cols-5 gap-2">
        {SCORES.map((text, index) => (
          <label key={text} className="flex min-h-20 cursor-pointer flex-col items-center justify-center gap-1 rounded-control border border-line-strong p-1 text-center transition-colors duration-150 hover:border-primary has-checked:border-primary has-checked:bg-primary has-checked:text-white has-focus-visible:outline-3 has-focus-visible:outline-offset-2 has-focus-visible:outline-primary">
            <input type="radio" name="score" value={index + 1} required className="sr-only" />
            <span className="text-2xl font-bold">{index + 1}</span>
            <span className="text-[12px] leading-tight sm:text-[13px]">{text}</span>
          </label>
        ))}
      </div>
    </fieldset>
  );
}
