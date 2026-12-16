package com.hendrilillo.fiskcompat.fsk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class FskScript {
   final Map<String, Integer> slots = new HashMap<>();
   final List<String> names = new ArrayList<>();
   private final List<FskScript.Stmt> statements = new ArrayList<>();
   public final List<String> errors = new ArrayList<>();
   private static final Pattern DROPPED = Pattern.compile("[+*/^%<>=!]\\s*-");
   private static final Pattern TARGET = Pattern.compile("^\\{[^}]*}\\s*(?:[+\\-*/]?=)?");

   public FskScript() {
   }

   public static FskScript compile(String source) {
      FskScript s = new FskScript();

      for (String raw : source.split("\\r?\\n")) {
         String line = raw;
         int c = raw.indexOf(59);
         if (c >= 0) {
            line = raw.substring(0, c);
         }

         line = line.trim();
         if (!line.isEmpty() && !DROPPED.matcher(expressionPart(line)).find()) {
            try {
               s.statements.add(new FskScript.Parser(s, line).statement());
            } catch (RuntimeException var9) {
               s.errors.add(line + "  <- " + var9.getMessage());
            }
         }
      }

      return s;
   }

   static String expressionPart(String line) {
      String rest = TARGET.matcher(line).replaceFirst("");
      rest = rest.replaceAll("\"[^\"]*\"", "\"\"");
      return rest.replace("-'>", " ~ ").replace("->", " ~ ");
   }

   public int slot(String name) {
      return this.slots.computeIfAbsent(name, n -> {
         this.names.add(n);
         return this.names.size() - 1;
      });
   }

   public Integer find(String name) {
      return this.slots.get(name);
   }

   public int size() {
      return this.names.size();
   }

   public List<String> names() {
      return this.names;
   }

   public void run(double[] vars, List<FskScript.Output> outputs) {
      for (FskScript.Stmt st : this.statements) {
         st.exec(vars, outputs);
      }
   }

   static double bool(boolean b) {
      return b ? 1.0 : 0.0;
   }

   static double interpolateRot(double a, double b, double t) {
      double d = b - a;

      while (d < -Math.PI) {
         d += Math.PI * 2;
      }

      while (d >= Math.PI) {
         d -= Math.PI * 2;
      }

      return a + t * d;
   }

   interface Expr {
      double eval(double[] var1);
   }

   public static record Output(String channel, double[] args) {
   }

   private static final class Parser {
      private final FskScript script;
      private final String s;
      private int i;

      Parser(FskScript script, String s) {
         this.script = script;
         this.s = s;
      }

      private void ws() {
         while (this.i < this.s.length() && Character.isWhitespace(this.s.charAt(this.i))) {
            this.i++;
         }
      }

      private boolean peek(String t) {
         this.ws();
         return this.s.startsWith(t, this.i);
      }

      private boolean eat(String t) {
         if (this.peek(t)) {
            this.i = this.i + t.length();
            return true;
         } else {
            return false;
         }
      }

      private void expect(String t) {
         if (!this.eat(t)) {
            throw new IllegalStateException("Se esperaba " + t + " en: " + this.s);
         }
      }

      private String varName() {
         this.expect("{");
         int end = this.s.indexOf(125, this.i);
         String name = this.s.substring(this.i, end).trim();
         this.i = end + 1;
         return name;
      }

      FskScript.Stmt statement() {
         this.ws();
         if (this.s.startsWith("out", this.i) && !this.s.startsWith("out_", this.i)) {
            this.i += 3;
            this.ws();
            this.expect("\"");
            int end = this.s.indexOf(34, this.i);
            String channel = this.s.substring(this.i, end);
            this.i = end + 1;
            this.expect("(");
            List<FskScript.Expr> args = new ArrayList<>();
            if (!this.peek(")")) {
               do {
                  args.add(this.or());
               } while (this.eat(","));
            }

            this.expect(")");
            FskScript.Expr[] a = args.toArray(new FskScript.Expr[0]);
            return (v, out) -> {
               if (out != null) {
                  double[] vals = new double[a.length];

                  for (int k = 0; k < a.length; k++) {
                     vals[k] = a[k].eval(v);
                  }

                  out.add(new FskScript.Output(channel, vals));
               }
            };
         } else {
            int slot = this.script.slot(this.varName());
            if (this.eat("@")) {
               FskScript.Expr weight = this.or();
               boolean rot;
               if (this.eat("-'>")) {
                  rot = true;
               } else {
                  this.expect("->");
                  rot = false;
               }

               FskScript.Expr target = this.or();
               return rot ? (v, out) -> v[slot] = FskScript.interpolateRot(v[slot], target.eval(v), weight.eval(v)) : (v, out) -> {
                  double w = weight.eval(v);
                  v[slot] += (target.eval(v) - v[slot]) * w;
               };
            } else {
               String[] ops = new String[]{"+=", "-=", "*=", "/=", "="};

               for (String op : ops) {
                  if (this.eat(op)) {
                     FskScript.Expr e = this.or();

                     return switch (op) {
                        case "+=" -> (v, out) -> v[slot] += e.eval(v);
                        case "-=" -> (v, out) -> v[slot] -= e.eval(v);
                        case "*=" -> (v, out) -> v[slot] *= e.eval(v);
                        case "/=" -> (v, out) -> v[slot] /= e.eval(v);
                        default -> (v, out) -> v[slot] = e.eval(v);
                     };
                  }
               }

               throw new IllegalStateException("Sentencia no v\u00e1lida: " + this.s);
            }
         }
      }

      FskScript.Expr or() {
         FskScript.Expr l = this.and();

         while (this.eat("||")) {
            FskScript.Expr a = l;
            FskScript.Expr b = this.and();
            l = v -> FskScript.bool(a.eval(v) != 0.0 || b.eval(v) != 0.0);
         }

         return l;
      }

      FskScript.Expr and() {
         FskScript.Expr l = this.cmp();

         while (this.eat("&&")) {
            FskScript.Expr a = l;
            FskScript.Expr b = this.cmp();
            l = v -> FskScript.bool(a.eval(v) != 0.0 && b.eval(v) != 0.0);
         }

         return l;
      }

      FskScript.Expr cmp() {
         FskScript.Expr a = this.add();
         String[] ops = new String[]{"==", "!=", "<=", ">=", "<", ">"};

         for (String op : ops) {
            if (this.peek(op)) {
               if (op.equals(">")) {
               }

               this.i = this.i + op.length();
               FskScript.Expr b = this.add();

               return switch (op) {
                  case "==" -> v -> FskScript.bool(a.eval(v) == b.eval(v));
                  case "!=" -> v -> FskScript.bool(a.eval(v) != b.eval(v));
                  case "<=" -> v -> FskScript.bool(a.eval(v) <= b.eval(v));
                  case ">=" -> v -> FskScript.bool(a.eval(v) >= b.eval(v));
                  case "<" -> v -> FskScript.bool(a.eval(v) < b.eval(v));
                  default -> v -> FskScript.bool(a.eval(v) > b.eval(v));
               };
            }
         }

         return a;
      }

      private boolean atBinaryMinus() {
         return this.peek("-") && !this.peek("->") && !this.peek("-'>") && !this.peek("-=");
      }

      FskScript.Expr add() {
         FskScript.Expr l = this.mul();

         while (true) {
            while (!this.peek("+") || this.peek("+=")) {
               if (!this.atBinaryMinus()) {
                  return l;
               }

               this.i++;
               FskScript.Expr a = l;
               FskScript.Expr b = this.mul();
               l = v -> a.eval(v) - b.eval(v);
            }

            this.i++;
            FskScript.Expr a = l;
            FskScript.Expr b = this.mul();
            l = v -> a.eval(v) + b.eval(v);
         }
      }

      private boolean startsPrimary() {
         this.ws();
         if (this.i >= this.s.length()) {
            return false;
         } else {
            char c = this.s.charAt(this.i);
            return c == '{' || c == '(' || Character.isDigit(c) || c == '.' || Character.isLetter(c);
         }
      }

      FskScript.Expr mul() {
         FskScript.Expr l = this.unary();

         while (true) {
            while (!this.peek("*") || this.peek("*=")) {
               if (this.peek("/") && !this.peek("/=")) {
                  this.i++;
                  FskScript.Expr a = l;
                  FskScript.Expr b = this.unary();
                  l = v -> a.eval(v) / b.eval(v);
               } else if (this.peek("%")) {
                  this.i++;
                  FskScript.Expr a = l;
                  FskScript.Expr b = this.unary();
                  l = v -> a.eval(v) % b.eval(v);
               } else {
                  if (!this.startsPrimary()) {
                     return l;
                  }

                  FskScript.Expr a = l;
                  FskScript.Expr b = this.pow();
                  l = v -> a.eval(v) * b.eval(v);
               }
            }

            this.i++;
            FskScript.Expr a = l;
            FskScript.Expr b = this.unary();
            l = v -> a.eval(v) * b.eval(v);
         }
      }

      FskScript.Expr unary() {
         if (this.atBinaryMinus()) {
            this.i++;
            FskScript.Expr e = this.unary();
            return v -> -e.eval(v);
         } else if (this.peek("!") && !this.peek("!=")) {
            this.i++;
            FskScript.Expr e = this.unary();
            return v -> FskScript.bool(e.eval(v) == 0.0);
         } else {
            return this.pow();
         }
      }

      FskScript.Expr pow() {
         FskScript.Expr base = this.postfix();
         if (this.eat("^")) {
            FskScript.Expr e = this.unary();
            return v -> Math.pow(base.eval(v), e.eval(v));
         } else {
            return base;
         }
      }

      FskScript.Expr postfix() {
         FskScript.Expr e = this.primary();

         while (this.peek("'") && !this.peek("'>")) {
            this.i++;
            FskScript.Expr x = e;
            e = v -> Math.toRadians(x.eval(v));
         }

         return e;
      }

      FskScript.Expr primary() {
         this.ws();
         if (this.i >= this.s.length()) {
            throw new IllegalStateException("Fin inesperado: " + this.s);
         } else {
            char c = this.s.charAt(this.i);
            if (c == '(') {
               this.i++;
               FskScript.Expr e = this.or();
               this.expect(")");
               return e;
            } else if (c == '{') {
               int slot = this.script.slot(this.varName());
               return v -> v[slot];
            } else if (Character.isDigit(c) || c == '.') {
               int start = this.i;

               while (this.i < this.s.length() && (Character.isDigit(this.s.charAt(this.i)) || this.s.charAt(this.i) == '.')) {
                  this.i++;
               }

               if (this.i < this.s.length()
                  && (this.s.charAt(this.i) == 'E' || this.s.charAt(this.i) == 'e')
                  && this.i + 1 < this.s.length()
                  && (Character.isDigit(this.s.charAt(this.i + 1)) || this.s.charAt(this.i + 1) == '-')) {
                  this.i += 2;

                  while (this.i < this.s.length() && Character.isDigit(this.s.charAt(this.i))) {
                     this.i++;
                  }
               }

               double d = Double.parseDouble(this.s.substring(start, this.i));
               return v -> d;
            } else if (!Character.isLetter(c) && c != '_') {
               throw new IllegalStateException("S\u00edmbolo inesperado '" + c + "' en: " + this.s);
            } else {
               int start = this.i;

               while (this.i < this.s.length() && (Character.isLetterOrDigit(this.s.charAt(this.i)) || this.s.charAt(this.i) == '_')) {
                  this.i++;
               }

               String name = this.s.substring(start, this.i);
               switch (name) {
                  case "pi":
                     if (this.peek("(") && this.s.startsWith("()", this.i)) {
                        this.i += 2;
                     }

                     return v -> Math.PI;
                  case "true":
                     return v -> 1.0;
                  case "false":
                     return v -> 0.0;
                  default:
                     List<FskScript.Expr> args = new ArrayList<>();
                     if (this.peek("(")) {
                        this.expect("(");
                        if (!this.peek(")")) {
                           do {
                              args.add(this.or());
                           } while (this.eat(","));
                        }

                        this.expect(")");
                     } else {
                        args.add(this.postfix());
                     }

                     return Functions.create(name, args.toArray(new FskScript.Expr[0]));
               }
            }
         }
      }
   }

   interface Stmt {
      void exec(double[] var1, List<FskScript.Output> var2);
   }
}
