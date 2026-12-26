import React, { useEffect, useState } from 'react';
import {
  fmtDate,
  fmtDateTime,
  maskDateRu,
  parseDateRu,
  maskDateTimeRu,
  parseDateTimeRu,
} from './util.js';

/** Date input in ДД.ММ.ГГГГ format; value/onChange use ISO "YYYY-MM-DD". */
export function DateField({ value, onChange, required, ...rest }) {
  const [text, setText] = useState(fmtDate(value));

  useEffect(() => {
    setText(fmtDate(value));
  }, [value]);

  return (
    <input
      {...rest}
      className={'input' + (rest.className ? ' ' + rest.className : '')}
      inputMode="numeric"
      autoComplete="off"
      placeholder="ДД.ММ.ГГГГ"
      value={text}
      required={required}
      onChange={(e) => {
        const next = maskDateRu(e.target.value);
        setText(next);
        if (next.length === 0) onChange('');
        else if (next.length === 10) onChange(parseDateRu(next));
      }}
      onBlur={() => {
        if (text.length === 10 && !parseDateRu(text)) setText(fmtDate(value));
      }}
    />
  );
}

/** Date+time input in ДД.ММ.ГГГГ ЧЧ:ММ format; value/onChange use "YYYY-MM-DDTHH:mm". */
export function DateTimeField({ value, onChange, required, ...rest }) {
  const [text, setText] = useState(fmtDateTime(value));

  useEffect(() => {
    setText(fmtDateTime(value));
  }, [value]);

  return (
    <input
      {...rest}
      className={'input' + (rest.className ? ' ' + rest.className : '')}
      inputMode="numeric"
      autoComplete="off"
      placeholder="ДД.ММ.ГГГГ ЧЧ:ММ"
      value={text}
      required={required}
      onChange={(e) => {
        const next = maskDateTimeRu(e.target.value);
        setText(next);
        if (next.length === 0) onChange('');
        else if (next.length === 16) onChange(parseDateTimeRu(next));
      }}
      onBlur={() => {
        if (text.length === 16 && !parseDateTimeRu(text)) setText(fmtDateTime(value));
      }}
    />
  );
}
