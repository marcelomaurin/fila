unit uIdioma;

{$mode objfpc}{$H+}

interface

uses
  Classes, SysUtils, Controls, StdCtrls, ExtCtrls, ComCtrls, Buttons,
  Menus, Forms, Grids, DBGrids, uIdiomaCore;

type
  TIdiomaInfo = uIdiomaCore.TIdiomaInfo;

const
  IDIOMAS_SUPORTADOS: array[0..9] of TIdiomaInfo = (
    (Codigo: 'pt'; NomeNativo: 'Português (Brasil)'; InnoNome: 'brazilianportuguese'),
    (Codigo: 'en'; NomeNativo: 'English';            InnoNome: 'english'),
    (Codigo: 'es'; NomeNativo: 'Español';            InnoNome: 'spanish'),
    (Codigo: 'ar'; NomeNativo: 'العربية';            InnoNome: 'arabic'),
    (Codigo: 'hi'; NomeNativo: 'हिन्दी';             InnoNome: 'hindi'),
    (Codigo: 'de'; NomeNativo: 'Deutsch';            InnoNome: 'german'),
    (Codigo: 'fr'; NomeNativo: 'Français';           InnoNome: 'french'),
    (Codigo: 'ru'; NomeNativo: 'Русский';            InnoNome: 'russian'),
    (Codigo: 'ja'; NomeNativo: '日本語';             InnoNome: 'japanese'),
    (Codigo: 'zh'; NomeNativo: '简体中文';           InnoNome: 'chinesesimplified')
  );

function IdiomaAtual: string;
function IndiceIdiomaAtual: Integer;
function NormalizarCodigoIdioma(const ACodigo: string): string;
function NomeNativoIdioma(const ACodigo: string): string;
procedure DefinirIdioma(const ACodigo: string);
function CarregarIdiomaInicial(const AFallback: string = 'pt'): string;
procedure SalvarIdiomaConfig(const ACodigo: string);
function Tr(const ATexto: string): string;
function TrFmt(const ATexto: string; const Args: array of const): string;
procedure TraduzirControle(ARoot: TComponent);
procedure TraduzirFormulario(AForm: TForm);
procedure TraduzirTodosFormularios;
procedure PopularComboIdiomas(ACombo: TComboBox);

implementation

type
  TOrigTexto = record
    Obj: Pointer;
    Prop: Integer; { 0=Caption, 1=Hint, 2=TextHint, 100+=Grid/StatusBar col }
    Valor: string;
  end;

  TOrigLista = record
    Obj: Pointer;
    Itens: array of string;
  end;

var
  GOrigTextos: array of TOrigTexto;
  GOrigListas: array of TOrigLista;

function IdiomaAtual: string;
begin
  Result := uIdiomaCore.IdiomaAtual;
end;

function IndiceIdiomaAtual: Integer;
begin
  Result := uIdiomaCore.IndiceIdiomaAtual;
end;

function NormalizarCodigoIdioma(const ACodigo: string): string;
begin
  Result := uIdiomaCore.NormalizarCodigoIdioma(ACodigo);
end;

function NomeNativoIdioma(const ACodigo: string): string;
begin
  Result := uIdiomaCore.NomeNativoIdioma(ACodigo);
end;

procedure DefinirIdioma(const ACodigo: string);
begin
  uIdiomaCore.DefinirIdioma(ACodigo);
end;

function CarregarIdiomaInicial(const AFallback: string = 'pt'): string;
begin
  Result := uIdiomaCore.CarregarIdiomaInicial(AFallback);
end;

procedure SalvarIdiomaConfig(const ACodigo: string);
begin
  uIdiomaCore.SalvarIdiomaConfig(ACodigo);
end;

function Tr(const ATexto: string): string;
begin
  Result := uIdiomaCore.Tr(ATexto);
end;

function TrFmt(const ATexto: string; const Args: array of const): string;
begin
  Result := uIdiomaCore.TrFmt(ATexto, Args);
end;

function ObterOuRegistrarOrig(Obj: Pointer; Prop: Integer; const Atual: string): string;
var
  I, N: Integer;
begin
  for I := 0 to High(GOrigTextos) do
  begin
    if (GOrigTextos[I].Obj = Obj) and (GOrigTextos[I].Prop = Prop) then
      Exit(GOrigTextos[I].Valor);
  end;
  N := Length(GOrigTextos);
  SetLength(GOrigTextos, N + 1);
  GOrigTextos[N].Obj := Obj;
  GOrigTextos[N].Prop := Prop;
  GOrigTextos[N].Valor := Atual;
  Result := Atual;
end;

procedure ObterOuRegistrarLista(Obj: Pointer; Items: TStrings; out Orig: TStringArray);
var
  I, J, N: Integer;
begin
  for I := 0 to High(GOrigListas) do
  begin
    if GOrigListas[I].Obj = Obj then
    begin
      if Length(GOrigListas[I].Itens) = Items.Count then
      begin
        SetLength(Orig, Length(GOrigListas[I].Itens));
        for J := 0 to High(Orig) do
          Orig[J] := GOrigListas[I].Itens[J];
        Exit;
      end;
      SetLength(GOrigListas[I].Itens, Items.Count);
      SetLength(Orig, Items.Count);
      for J := 0 to Items.Count - 1 do
      begin
        GOrigListas[I].Itens[J] := Items[J];
        Orig[J] := Items[J];
      end;
      Exit;
    end;
  end;

  N := Length(GOrigListas);
  SetLength(GOrigListas, N + 1);
  GOrigListas[N].Obj := Obj;
  SetLength(GOrigListas[N].Itens, Items.Count);
  SetLength(Orig, Items.Count);
  for J := 0 to Items.Count - 1 do
  begin
    GOrigListas[N].Itens[J] := Items[J];
    Orig[J] := Items[J];
  end;
end;

function PareceCaminhoOuNumero(const S: string): Boolean;
var
  T: string;
begin
  T := Trim(S);
  if T = '' then Exit(True);
  if (T = '-') or (T = '<') or (T = '>') then Exit(True);
  if (Pos(':\', T) > 0) or (Pos('.db', LowerCase(T)) > 0) or (Pos('.dll', LowerCase(T)) > 0) then
    Exit(True);
  if (Pos('@', T) > 0) and (Pos(' ', T) = 0) then
    Exit(True);
  Result := False;
end;

procedure TraduzirProp(Obj: Pointer; Prop: Integer; var Valor: string);
var
  Orig: string;
begin
  if PareceCaminhoOuNumero(Valor) then
    Exit;
  Orig := ObterOuRegistrarOrig(Obj, Prop, Valor);
  Valor := Tr(Orig);
end;

procedure TraduzirControle(ARoot: TComponent);
var
  I, J, IdxSel: Integer;
  S: string;
  OrigItens: TStringArray;
  CB: TComboBox;
  RG: TRadioGroup;
  LB: TListBox;
  MI: TMenuItem;
  SG: TStringGrid;
  DG: TDBGrid;
  SB: TStatusBar;
begin
  if not Assigned(ARoot) then
    Exit;

  { Tag = -999 marca controles que nao devem ser traduzidos (ex.: combo de idiomas) }
  if ARoot.Tag = -999 then
    Exit;

  if ARoot is TControl then
  begin
    if TControl(ARoot).Hint <> '' then
    begin
      S := TControl(ARoot).Hint;
      TraduzirProp(ARoot, 1, S);
      TControl(ARoot).Hint := S;
    end;
  end;

  if ARoot is TForm then
  begin
    S := TForm(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TForm(ARoot).Caption := S;
  end
  else if ARoot is TLabel then
  begin
    S := TLabel(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TLabel(ARoot).Caption := S;
  end
  else if ARoot is TButton then
  begin
    S := TButton(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TButton(ARoot).Caption := S;
  end
  else if ARoot is TBitBtn then
  begin
    S := TBitBtn(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TBitBtn(ARoot).Caption := S;
  end
  else if ARoot is TSpeedButton then
  begin
    S := TSpeedButton(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TSpeedButton(ARoot).Caption := S;
  end
  else if ARoot is TCheckBox then
  begin
    S := TCheckBox(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TCheckBox(ARoot).Caption := S;
  end
  else if ARoot is TRadioButton then
  begin
    S := TRadioButton(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TRadioButton(ARoot).Caption := S;
  end
  else if ARoot is TGroupBox then
  begin
    S := TGroupBox(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TGroupBox(ARoot).Caption := S;
  end
  else if ARoot is TTabSheet then
  begin
    S := TTabSheet(ARoot).Caption;
    TraduzirProp(ARoot, 0, S);
    TTabSheet(ARoot).Caption := S;
  end
  else if ARoot is TPanel then
  begin
    S := TPanel(ARoot).Caption;
    if Trim(S) <> '' then
    begin
      TraduzirProp(ARoot, 0, S);
      TPanel(ARoot).Caption := S;
    end;
  end
  else if ARoot is TEdit then
  begin
    if TEdit(ARoot).TextHint <> '' then
    begin
      S := TEdit(ARoot).TextHint;
      TraduzirProp(ARoot, 2, S);
      TEdit(ARoot).TextHint := S;
    end;
  end
  else if ARoot is TComboBox then
  begin
    CB := TComboBox(ARoot);
    if (CB.Style = csDropDownList) and (CB.Items.Count > 0) then
    begin
      IdxSel := CB.ItemIndex;
      ObterOuRegistrarLista(CB, CB.Items, OrigItens);
      CB.Items.BeginUpdate;
      try
        for J := 0 to High(OrigItens) do
          CB.Items[J] := Tr(OrigItens[J]);
      finally
        CB.Items.EndUpdate;
      end;
      if (IdxSel >= 0) and (IdxSel < CB.Items.Count) then
        CB.ItemIndex := IdxSel;
    end;
  end
  else if ARoot is TRadioGroup then
  begin
    RG := TRadioGroup(ARoot);
    S := RG.Caption;
    TraduzirProp(RG, 0, S);
    RG.Caption := S;
    if RG.Items.Count > 0 then
    begin
      IdxSel := RG.ItemIndex;
      ObterOuRegistrarLista(RG, RG.Items, OrigItens);
      RG.Items.BeginUpdate;
      try
        for J := 0 to High(OrigItens) do
          RG.Items[J] := Tr(OrigItens[J]);
      finally
        RG.Items.EndUpdate;
      end;
      if (IdxSel >= 0) and (IdxSel < RG.Items.Count) then
        RG.ItemIndex := IdxSel;
    end;
  end
  else if ARoot is TListBox then
  begin
    LB := TListBox(ARoot);
    if LB.Items.Count > 0 then
    begin
      IdxSel := LB.ItemIndex;
      ObterOuRegistrarLista(LB, LB.Items, OrigItens);
      LB.Items.BeginUpdate;
      try
        for J := 0 to High(OrigItens) do
          LB.Items[J] := Tr(OrigItens[J]);
      finally
        LB.Items.EndUpdate;
      end;
      if (IdxSel >= 0) and (IdxSel < LB.Items.Count) then
        LB.ItemIndex := IdxSel;
    end;
  end
  else if ARoot is TStringGrid then
  begin
    SG := TStringGrid(ARoot);
    if (SG.FixedRows > 0) and (SG.RowCount > 0) then
    begin
      for J := 0 to SG.ColCount - 1 do
      begin
        S := SG.Cells[J, 0];
        if Trim(S) <> '' then
        begin
          TraduzirProp(SG, 100 + J, S);
          SG.Cells[J, 0] := S;
        end;
      end;
    end;
  end
  else if ARoot is TDBGrid then
  begin
    DG := TDBGrid(ARoot);
    for J := 0 to DG.Columns.Count - 1 do
    begin
      S := DG.Columns[J].Title.Caption;
      if Trim(S) <> '' then
      begin
        TraduzirProp(DG.Columns[J], 0, S);
        DG.Columns[J].Title.Caption := S;
      end;
    end;
  end
  else if ARoot is TStatusBar then
  begin
    SB := TStatusBar(ARoot);
    for J := 0 to SB.Panels.Count - 1 do
    begin
      S := SB.Panels[J].Text;
      if Trim(S) <> '' then
      begin
        TraduzirProp(SB, 100 + J, S);
        SB.Panels[J].Text := S;
      end;
    end;
  end
  else if ARoot is TMainMenu then
  begin
    for I := 0 to TMainMenu(ARoot).Items.Count - 1 do
      TraduzirControle(TMainMenu(ARoot).Items[I]);
  end
  else if ARoot is TPopupMenu then
  begin
    for I := 0 to TPopupMenu(ARoot).Items.Count - 1 do
      TraduzirControle(TPopupMenu(ARoot).Items[I]);
  end
  else if ARoot is TMenuItem then
  begin
    MI := TMenuItem(ARoot);
    if (MI.Caption <> '') and (MI.Caption <> '-') then
    begin
      S := MI.Caption;
      TraduzirProp(MI, 0, S);
      MI.Caption := S;
    end;
    for I := 0 to MI.Count - 1 do
      TraduzirControle(MI.Items[I]);
  end;

  for I := 0 to ARoot.ComponentCount - 1 do
    TraduzirControle(ARoot.Components[I]);

  if ARoot is TWinControl then
    for I := 0 to TWinControl(ARoot).ControlCount - 1 do
      if TWinControl(ARoot).Controls[I].Owner <> ARoot then
        TraduzirControle(TWinControl(ARoot).Controls[I]);
end;

procedure TraduzirFormulario(AForm: TForm);
begin
  TraduzirControle(AForm);
end;

procedure TraduzirTodosFormularios;
var
  I: Integer;
begin
  for I := 0 to Screen.FormCount - 1 do
    TraduzirFormulario(Screen.Forms[I]);
end;

procedure PopularComboIdiomas(ACombo: TComboBox);
var
  I: Integer;
begin
  if not Assigned(ACombo) then
    Exit;
  ACombo.Tag := -999;
  ACombo.Style := csDropDownList;
  ACombo.Items.BeginUpdate;
  try
    ACombo.Items.Clear;
    for I := Low(IDIOMAS_SUPORTADOS) to High(IDIOMAS_SUPORTADOS) do
      ACombo.Items.Add(IDIOMAS_SUPORTADOS[I].NomeNativo);
  finally
    ACombo.Items.EndUpdate;
  end;
  ACombo.ItemIndex := IndiceIdiomaAtual;
end;

end.
